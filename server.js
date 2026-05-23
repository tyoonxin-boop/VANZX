const express = require('express');
const fs = require('fs');
const path = require('path');
const ExcelJS = require('exceljs');
const QRCode = require('qrcode');

const app = express();
const xlsxPath = path.join(__dirname, 'tokens.xlsx');
const orders = new Map();
const customQrPath = path.join(__dirname, 'custom-qr.png');

app.use(express.json());
app.use(express.static(path.join(__dirname)));

async function getCustomQrDataUrl() {
  if (!fs.existsSync(customQrPath)) return null;
  const buf = await fs.promises.readFile(customQrPath);
  const ext = path.extname(customQrPath).toLowerCase();
  const mime = ext === '.png' ? 'image/png' : (ext === '.jpg' || ext === '.jpeg') ? 'image/jpeg' : 'application/octet-stream';
  return `data:${mime};base64,${buf.toString('base64')}`;
}

async function saveTokenToExcel(token, deviceId = '', deviceInfo = '') {
  const workbook = new ExcelJS.Workbook();
  let sheet;

  if (fs.existsSync(xlsxPath)) {
    await workbook.xlsx.readFile(xlsxPath);
    sheet = workbook.getWorksheet(1);
  } else {
    sheet = workbook.addWorksheet('Tokens');
    sheet.addRow(['Token', 'Device ID', 'Device Info', 'Waktu']);
  }

  sheet.addRow([token, deviceId, deviceInfo, new Date().toISOString()]);
  await workbook.xlsx.writeFile(xlsxPath);
}

function generateToken() {
  return 'TOK' + Math.random().toString(36).slice(2, 10).toUpperCase();
}

app.post('/create-payment', async (req, res) => {
  const { deviceId, amount, purchaseType } = req.body;
  if (!deviceId) return res.status(400).json({ error: 'Device ID diperlukan' });

  const orderId = 'order-' + Date.now() + '-' + Math.random().toString(36).slice(2, 8);
  const paymentData = `WiFiPayment:${orderId}:${amount || 5000}`;

  // gunakan custom QR kalau tersedia, kalau tidak buat QR dari paymentData
  let qrDataUrl = await getCustomQrDataUrl();
  if (!qrDataUrl) {
    qrDataUrl = await QRCode.toDataURL(paymentData);
  }

  const createdAt = new Date().toISOString();
  const expiresAt = new Date(Date.now() + 10 * 60 * 1000).toISOString(); // 10 menit
  
  orders.set(orderId, {
    deviceId,
    amount: amount || 5000,
    status: 'pending',
    purchaseType: purchaseType || 'token',
    createdAt,
    expiresAt
  });

  // Auto reject setelah 10 menit
  setTimeout(() => {
    const order = orders.get(orderId);
    if (order && order.status === 'pending') {
      order.status = 'rejected';
      orders.set(orderId, order);
    }
  }, 10 * 60 * 1000);

  res.json({ orderId, qrDataUrl, amount: amount || 5000, expiresAt });
});

// admin: list orders
app.get('/admin/orders', (req, res) => {
  const list = Array.from(orders.entries()).map(([orderId, o]) => ({ orderId, ...o }));
  res.json({ orders: list });
});

// admin: accept payment (generate token, save to xlsx)
app.post('/admin/accept', async (req, res) => {
  const { orderId } = req.body;
  const order = orders.get(orderId);
  if (!order) return res.status(400).json({ error: 'Order tidak ditemukan' });
  if (order.status !== 'pending') return res.status(400).json({ error: 'Order bukan pending' });

  order.status = 'paid';
  const token = generateToken();
  order.token = token;
  order.paidAt = new Date().toISOString();

  await saveTokenToExcel(token, order.deviceId || '', order.purchaseType || '');
  orders.set(orderId, order);

  res.json({ success: true, token });
});

// admin: reject payment
app.post('/admin/reject', (req, res) => {
  const { orderId } = req.body;
  const order = orders.get(orderId);
  if (!order) return res.status(400).json({ error: 'Order tidak ditemukan' });
  
  order.status = 'rejected';
  orders.set(orderId, order);
  res.json({ success: true });
});

// admin: delete order
app.post('/admin/delete', (req, res) => {
  const { orderId } = req.body;
  if (!orders.has(orderId)) return res.status(400).json({ error: 'Order tidak ditemukan' });
  
  orders.delete(orderId);
  res.json({ success: true });
});

// check order status (used by client polling)
app.get('/order-status/:orderId', (req, res) => {
  const order = orders.get(req.params.orderId);
  if (!order) return res.status(404).json({ error: 'Order tidak ditemukan' });
  res.json({ status: order.status, token: order.token || null });
});

// validate/use token in login menu
app.post('/use-token', async (req, res) => {
  const { token } = req.body;
  if (!token) return res.status(400).json({ error: 'Token diperlukan' });

  if (!fs.existsSync(xlsxPath)) return res.status(404).json({ error: 'Tokens file not found' });

  const workbook = new ExcelJS.Workbook();
  await workbook.xlsx.readFile(xlsxPath);
  const sheet = workbook.getWorksheet(1);
  if (!sheet) return res.status(404).json({ error: 'Sheet tokens tidak ditemukan' });

  let found = false;
  sheet.eachRow((row, rowNumber) => {
    if (rowNumber === 1) return; // header
    const cellToken = row.getCell(1).text;
    if (cellToken === token) found = true;
  });

  if (!found) return res.status(400).json({ success: false, error: 'Token tidak valid' });
  res.json({ success: true });
});

app.get('/admin', (req, res) => {
  res.sendFile(path.join(__dirname, 'admin.html'));
});

app.listen(3000, () => {
  console.log('Server berjalan di http://localhost:3000');
});