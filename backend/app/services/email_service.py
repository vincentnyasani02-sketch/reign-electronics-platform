import os
import smtplib
import logging
import threading
import json
from email.mime.multipart import MIMEMultipart
from email.mime.text import MIMEText

import sys

logger = logging.getLogger("ReignEmailService")

def _safe_print(text: str):
    """Print to console safely on Windows and non-UTF8 terminals."""
    try:
        print(text)
    except Exception:
        try:
            encoding = getattr(sys.stdout, 'encoding', None) or 'ascii'
            clean = text.encode(encoding, errors='replace').decode(encoding)
            print(clean)
        except Exception:
            pass

def _get_val(obj, attr_name, dict_key=None, default=None):
    """Safely get a value from either a dictionary or an ORM Model object."""
    if obj is None:
        return default
    if dict_key is None:
        dict_key = attr_name
    if isinstance(obj, dict):
        return obj.get(dict_key, default)
    val = getattr(obj, attr_name, None)
    if val is not None:
        return val
    if dict_key != attr_name:
        val = getattr(obj, dict_key, None)
        if val is not None:
            return val
    return default

def get_smtp_config():
    """Retrieve SMTP configuration from environment variables."""
    return {
        "server": os.getenv("MAIL_SERVER", "smtp.gmail.com").strip(),
        "port": int(os.getenv("MAIL_PORT", "587")),
        "use_tls": os.getenv("MAIL_USE_TLS", "True").lower() in ("true", "1", "yes"),
        "use_ssl": os.getenv("MAIL_USE_SSL", "False").lower() in ("true", "1", "yes"),
        "username": os.getenv("MAIL_USERNAME", "vincentnyasani02@gmail.com").strip(),
        "password": os.getenv("MAIL_PASSWORD", "").replace(" ", "").strip(),
        "default_sender": os.getenv("MAIL_DEFAULT_SENDER", "vincentnyasani02@gmail.com").strip() or "vincentnyasani02@gmail.com",
        "sender_name": os.getenv("MAIL_SENDER_NAME", "Reign Electronics & Mali Mali").strip(),
        "admin_email": os.getenv("ADMIN_NOTIFICATION_EMAIL", "vincentnyasani02@gmail.com").strip()
    }

def send_email_sync(to_email, subject, html_content, text_content=None):
    """
    Synchronously send an email using SMTP.
    Returns (success: bool, message: str)
    """
    try:
        config = get_smtp_config()
        sender_addr = config["default_sender"]
        sender_name = config["sender_name"]
        username = config["username"]
        password = config["password"]
        server_host = config["server"]
        server_port = config["port"]

        if not sender_addr or not username or not password:
            msg = f"[EMAIL-SIMULATION] SMTP not configured in .env (MAIL_PASSWORD empty). Notification logged for {to_email}: '{subject}'"
            logger.warning(msg)
            _safe_print(f"[REIGN-EMAIL] {msg}")
            return False, "SMTP credentials missing in .env. Please set MAIL_PASSWORD (e.g. Gmail App Password)."

        msg = MIMEMultipart("alternative")
        msg["Subject"] = subject
        msg["From"] = f"{sender_name} <{sender_addr}>"
        msg["To"] = to_email

        if not text_content:
            text_content = f"Your Reign Electronics notification is in this email. Please open in an HTML compatible mail client."

        msg.attach(MIMEText(text_content, "plain"))
        msg.attach(MIMEText(html_content, "html"))

        if config["use_ssl"]:
            server = smtplib.SMTP_SSL(server_host, server_port, timeout=12)
        else:
            server = smtplib.SMTP(server_host, server_port, timeout=12)
            server.ehlo()
            if config["use_tls"]:
                server.starttls()
                server.ehlo()

        server.login(username, password)
        server.sendmail(sender_addr, [to_email], msg.as_string())
        server.quit()

        logger.info(f"Successfully sent email to {to_email}")
        _safe_print(f"[REIGN-EMAIL-SUCCESS] Email dispatched to {to_email} via {server_host}:{server_port}")
        return True, "Email dispatched successfully"

    except Exception as e:
        err_msg = f"Failed to send email to {to_email}: {str(e)}"
        logger.error(err_msg)
        _safe_print(f"[REIGN-EMAIL-ERROR] {err_msg}")
        return False, err_msg

# =========================================================================
# 1. TWO-FACTOR AUTHENTICATION (2FA) EMAIL
# =========================================================================
def generate_2fa_html(recipient_name, otp_code, purpose="Two-Factor Authentication", expires_in_minutes=5):
    """Generate a high-end, responsive HTML email for 2FA security codes."""
    display_name = recipient_name if recipient_name and recipient_name != "None" else "Valued Staff Member"

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Your Reign Security Verification Code</title>
  <style>
    body {{ margin: 0; padding: 0; background-color: #0b0f19; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; color: #f1f5f9; }}
    .email-wrapper {{ width: 100%; background-color: #0b0f19; padding: 30px 15px; box-sizing: border-box; }}
    .email-container {{ max-width: 540px; margin: 0 auto; background: #131b2e; border: 1px solid rgba(255, 255, 255, 0.1); border-radius: 20px; overflow: hidden; box-shadow: 0 20px 40px rgba(0, 0, 0, 0.6); }}
    .email-header {{ background: linear-gradient(135deg, #10b981 0%, #059669 100%); padding: 28px 30px; text-align: center; }}
    .brand-title {{ color: #ffffff; font-size: 22px; font-weight: 800; margin: 0; letter-spacing: -0.5px; }}
    .brand-sub {{ color: rgba(255, 255, 255, 0.9); font-size: 13px; margin-top: 4px; font-weight: 500; }}
    .email-body {{ padding: 34px 30px; color: #cbd5e1; font-size: 15px; line-height: 1.6; }}
    .greeting {{ font-size: 17px; font-weight: 700; color: #ffffff; margin-bottom: 12px; }}
    .code-box-container {{ margin: 26px 0; text-align: center; }}
    .code-box {{ display: inline-block; background: #0f172a; border: 2px dashed #10b981; border-radius: 14px; padding: 16px 28px; color: #2efa7a; font-size: 34px; font-weight: 800; letter-spacing: 10px; font-family: 'Courier New', Courier, monospace; text-shadow: 0 0 15px rgba(16, 185, 129, 0.3); }}
    .expiry-note {{ font-size: 13px; color: #94a3b8; margin-top: 8px; text-align: center; }}
    .security-notice {{ background: rgba(239, 68, 68, 0.08); border-left: 4px solid #ef4444; border-radius: 8px; padding: 12px 16px; font-size: 13px; color: #fca5a5; margin-top: 24px; }}
    .email-footer {{ border-top: 1px solid rgba(255, 255, 255, 0.06); padding: 22px 30px; text-align: center; font-size: 12px; color: #64748b; background: #0d1322; }}
  </style>
</head>
<body>
  <div class="email-wrapper">
    <div class="email-container">
      <div class="email-header">
        <h1 class="brand-title">Reign Electronics &amp; Mali Mali</h1>
        <div class="brand-sub">Enterprise Security &bull; 2-Step Identity Verification</div>
      </div>
      <div class="email-body">
        <div class="greeting">Hello {display_name},</div>
        <p>A sign-in attempt was detected for your account requiring <strong>{purpose}</strong>.</p>
        <p>Please enter the following 6-digit security verification code to authorize backoffice access:</p>
        
        <div class="code-box-container">
          <div class="code-box">{otp_code}</div>
          <div class="expiry-note">⏱ This code is valid for <strong>{expires_in_minutes} minutes</strong>. Do not share it with anyone.</div>
        </div>

        <div class="security-notice">
          <strong>Security Notice:</strong> If you did not initiate this login request, please safeguard your account immediately.
        </div>
      </div>
      <div class="email-footer">
        <div>Reign Electronics &bull; 48 Tech Avenue Flagship Hub &bull; Molo Town, Nakuru</div>
        <div style="margin-top: 6px; color: #94a3b8;">Unified Commerce &bull; Point of Sale &bull; Delivery Telemetry</div>
      </div>
    </div>
  </div>
</body>
</html>"""

def send_2fa_email(to_email, recipient_name, otp_code, purpose="Two-Factor Authentication", async_send=True):
    """
    Send a 2FA code email. Also ensures admin notification email (vincentnyasani02@gmail.com)
    receives the security code alert.
    """
    config = get_smtp_config()
    admin_email = config["admin_email"]

    subject = f"🔐 [Reign Security] 2-Step Verification Code: {otp_code}"
    html = generate_2fa_html(recipient_name, otp_code, purpose=purpose)
    text = f"Your Reign Electronics {purpose} security code is: {otp_code}. Valid for 5 minutes."

    def _worker():
        # Dispatch to target recipient
        send_email_sync(to_email, subject, html, text)
        # If logging in as another account, also alert admin email
        if admin_email and admin_email.lower() != to_email.lower():
            admin_subject = f"🔐 [Admin Notice] 2FA Code issued for {to_email}: {otp_code}"
            send_email_sync(admin_email, admin_subject, html, text)

    if async_send:
        threading.Thread(target=_worker, daemon=True).start()
        return True, "Email dispatch initiated asynchronously"
    else:
        _worker()
        return True, "Email dispatched"

# =========================================================================
# 2. NEW ORDER ALERT (TO ADMIN)
# =========================================================================
def generate_new_order_admin_html(order):
    """Generate HTML notification email for Admin when a new order is received."""
    order_id = _get_val(order, 'order_id', 'orderId', 'REG-0000')
    total = float(_get_val(order, 'total_amount', 'totalAmount', 0.0) or 0.0)
    customer = _get_val(order, 'customer_name', 'customerName', 'Valued Customer')
    phone = _get_val(order, 'customer_phone', 'customerPhone', 'N/A')
    address = _get_val(order, 'delivery_address', 'deliveryAddress', 'Molo Town')
    payment_method = _get_val(order, 'payment_method', 'paymentMethod', 'M-Pesa')
    payment_status = _get_val(order, 'payment_status', 'paymentStatus', 'Paid')
    summary = _get_val(order, 'items_summary', 'itemsSummary', 'Electronics & Household Essentials')
    order_type = str(_get_val(order, 'order_type', 'orderType', 'ecommerce')).upper()

    return f"""<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <style>
    body {{ margin:0; padding:0; background:#0b0f19; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; color:#f1f5f9; }}
    .card {{ max-width:560px; margin:20px auto; background:#131b2e; border:1px solid #1e293b; border-radius:18px; overflow:hidden; }}
    .header {{ background:linear-gradient(135deg, #ff7d3b 0%, #ea580c 100%); padding:24px 28px; text-align:center; }}
    .content {{ padding:28px; color:#cbd5e1; font-size:14px; line-height:1.6; }}
    .pill {{ display:inline-block; padding:4px 12px; border-radius:20px; font-size:12px; font-weight:bold; }}
    .pill-green {{ background:rgba(34,197,94,0.2); color:#4ade80; border:1px solid #22c55e; }}
    .pill-orange {{ background:rgba(255,125,59,0.2); color:#ff9a62; border:1px solid #ff7d3b; }}
    .info-box {{ background:#0f172a; border:1px solid #334155; border-radius:12px; padding:16px; margin:18px 0; }}
    .row {{ display:flex; justify-content:space-between; padding:6px 0; border-bottom:1px solid rgba(255,255,255,0.06); }}
    .label {{ color:#94a3b8; font-weight:500; }}
    .val {{ color:#ffffff; font-weight:bold; }}
    .total-val {{ color:#2efa7a; font-size:18px; font-weight:800; }}
    .footer {{ border-top:1px solid #1e293b; padding:16px; text-align:center; font-size:12px; color:#64748b; }}
  </style>
</head>
<body>
  <div style="padding:20px 10px;">
    <div class="card">
      <div class="header">
        <h2 style="margin:0; color:#ffffff; font-size:22px;">🚨 New Order Received!</h2>
        <div style="color:rgba(255,255,255,0.9); font-size:13px; margin-top:4px;">Reign Admin Backoffice Dispatch Alert</div>
      </div>
      <div class="content">
        <p>A new customer purchase has been placed on the Reign Commerce system:</p>
        
        <div class="info-box">
          <div class="row"><span class="label">Order ID:</span><span class="val">#{order_id}</span></div>
          <div class="row"><span class="label">Customer Name:</span><span class="val">{customer}</span></div>
          <div class="row"><span class="label">Phone:</span><span class="val">{phone}</span></div>
          <div class="row"><span class="label">Delivery Destination:</span><span class="val">{address}</span></div>
          <div class="row"><span class="label">Order Type:</span><span class="val">{order_type}</span></div>
          <div class="row"><span class="label">Payment Mode:</span><span class="val">{payment_method} ({payment_status})</span></div>
          <div class="row" style="border-bottom:none; padding-top:10px;"><span class="label">Total Amount:</span><span class="total-val">KSh {total:,.2f}</span></div>
        </div>

        <div style="background:#1e293b; border-radius:10px; padding:14px; margin-top:16px;">
          <div style="font-weight:bold; color:#ff9a62; margin-bottom:4px;">Items Purchased:</div>
          <div style="color:#ffffff;">{summary}</div>
        </div>

        <p style="margin-top:20px; font-size:13px; color:#94a3b8;">
          ⚡ <em>Log in to your Reign Admin Android application to allocate a delivery courier or dispatch this order.</em>
        </p>
      </div>
      <div class="footer">
        Reign Electronics Automated Dispatch Bot &bull; Flagship Depot Molo
      </div>
    </div>
  </div>
</body>
</html>"""

def send_admin_new_order_alert(order, async_send=True):
    """Notify admin (vincentnyasani02@gmail.com) immediately of new customer orders."""
    config = get_smtp_config()
    admin_email = config["admin_email"]
    order_id = _get_val(order, 'order_id', 'orderId', 'REG-0000')
    total = float(_get_val(order, 'total_amount', 'totalAmount', 0.0) or 0.0)
    customer = _get_val(order, 'customer_name', 'customerName', 'Valued Customer')

    subject = f"🛒 [NEW ORDER] #{order_id} - KSh {total:,.2f} from {customer}"
    html = generate_new_order_admin_html(order)
    text = f"New order #{order_id} received from {customer}. Total: KSh {total:,.2f}. Check Reign Admin App."

    if async_send:
        threading.Thread(target=send_email_sync, args=(admin_email, subject, html, text), daemon=True).start()
        return True, "Admin alert queued"
    else:
        return send_email_sync(admin_email, subject, html, text)

# =========================================================================
# 3. RIDER ALLOCATION ALERT (TO COURIER)
# =========================================================================
def generate_rider_assigned_html(rider, order):
    """Generate HTML notification email for Delivery Rider upon assignment."""
    rider_name = _get_val(rider, 'name', 'name', 'Courier')
    order_id = _get_val(order, 'order_id', 'orderId', 'REG-0000')
    customer = _get_val(order, 'customer_name', 'customerName', 'Valued Customer')
    phone = _get_val(order, 'customer_phone', 'customerPhone', 'N/A')
    address = _get_val(order, 'delivery_address', 'deliveryAddress', 'Molo Town')
    landmark = _get_val(order, 'landmark_notes', 'landmarkNotes', 'N/A') or 'N/A'
    payout = float(_get_val(order, 'rider_fee', 'riderFee', 150.0) or 150.0)
    pickup = _get_val(order, 'pickup_location', 'pickupLocation', 'Reign Central Depot • Posta Rd Flagship')
    summary = _get_val(order, 'items_summary', 'itemsSummary', 'Assorted package')
    return_cylinder = bool(_get_val(order, 'return_empty_cylinder', 'returnEmptyCylinder', False))
    collect_cash = bool(_get_val(order, 'collect_cash', 'collectCash', False))
    cash_amt = float(_get_val(order, 'cash_amount_to_collect', 'cashAmountToCollect', 0.0) or 0.0)

    return f"""<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <style>
    body {{ margin:0; padding:0; background:#0b0f19; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; color:#f1f5f9; }}
    .card {{ max-width:540px; margin:20px auto; background:#131b2e; border:1px solid #1e293b; border-radius:18px; overflow:hidden; }}
    .header {{ background:linear-gradient(135deg, #0284c7 0%, #0369a1 100%); padding:24px 28px; text-align:center; }}
    .content {{ padding:26px; color:#cbd5e1; font-size:14px; line-height:1.6; }}
    .box {{ background:#0f172a; border:1px solid #334155; border-radius:12px; padding:16px; margin:16px 0; }}
    .row {{ display:flex; justify-content:space-between; padding:6px 0; border-bottom:1px solid rgba(255,255,255,0.06); }}
    .val {{ color:#ffffff; font-weight:bold; }}
    .payout {{ color:#38bdf8; font-size:18px; font-weight:800; }}
    .special {{ background:rgba(245,158,11,0.12); border-left:4px solid #f59e0b; padding:10px 14px; border-radius:6px; margin-top:14px; font-size:13px; color:#fde68a; }}
  </style>
</head>
<body>
  <div style="padding:20px 10px;">
    <div class="card">
      <div class="header">
        <h2 style="margin:0; color:#ffffff; font-size:22px;">🏍️ New Delivery Allocated!</h2>
        <div style="color:rgba(255,255,255,0.9); font-size:13px; margin-top:4px;">Reign Logistics Fleet Dispatch</div>
      </div>
      <div class="content">
        <p>Hello <strong>{rider_name}</strong>,</p>
        <p>You have been assigned to deliver order <strong>#{order_id}</strong> by the backoffice team.</p>

        <div class="box">
          <div class="row"><span>Pickup Location:</span><span class="val">{pickup}</span></div>
          <div class="row"><span>Destination:</span><span class="val">{address}</span></div>
          <div class="row"><span>Landmark:</span><span class="val">{landmark}</span></div>
          <div class="row"><span>Customer:</span><span class="val">{customer} ({phone})</span></div>
          <div class="row"><span>Package Items:</span><span class="val">{summary}</span></div>
          <div class="row" style="border-bottom:none; padding-top:10px;"><span>Your Delivery Fee:</span><span class="payout">KSh {payout:,.2f}</span></div>
        </div>

        {f'<div class="special">⚠️ <strong>Gas Exchange:</strong> Please collect an empty cylinder from the customer upon delivery.</div>' if return_cylinder else ''}
        {f'<div class="special">💵 <strong>Cash on Delivery:</strong> Collect <strong>KSh {cash_amt:,.2f}</strong> cash before handing over the goods.</div>' if collect_cash else ''}

        <p style="margin-top:20px; font-size:13px; color:#94a3b8;">
          Open your Reign Rider mobile application to navigate to the customer location and update delivery status.
        </p>
      </div>
    </div>
  </div>
</body>
</html>"""

def send_rider_assignment_alert(rider, order, async_send=True):
    """Notify courier by email when admin allocates an order to them."""
    config = get_smtp_config()
    target_email = _get_val(rider, 'email', 'email', None)
    if not target_email or '@' not in target_email:
        target_email = config["admin_email"]  # CC admin so records are maintained

    order_id = _get_val(order, 'order_id', 'orderId', 'REG-0000')
    subject = f"🏍️ [DISPATCH] Order #{order_id} Allocated to You - Reign Logistics"
    html = generate_rider_assigned_html(rider, order)
    text = f"Order #{order_id} assigned to you for delivery. Open Reign Rider app."

    if async_send:
        threading.Thread(target=send_email_sync, args=(target_email, subject, html, text), daemon=True).start()
        return True, "Rider alert queued"
    else:
        return send_email_sync(target_email, subject, html, text)

# =========================================================================
# 4. CUSTOMER ORDER RECEIPT EMAIL
# =========================================================================
def generate_customer_receipt_html(order):
    """Generate high-end customer purchase invoice/receipt HTML."""
    order_id = _get_val(order, 'order_id', 'orderId', 'REG-0000')
    total = float(_get_val(order, 'total_amount', 'totalAmount', 0.0) or 0.0)
    customer = _get_val(order, 'customer_name', 'customerName', 'Valued Customer')
    address = _get_val(order, 'delivery_address', 'deliveryAddress', 'Molo Town')
    payment_method = _get_val(order, 'payment_method', 'paymentMethod', 'M-Pesa Express')
    payment_status = _get_val(order, 'payment_status', 'paymentStatus', 'Paid')
    items_json = _get_val(order, 'items_json', 'itemsJson', '[]')
    items = []
    try:
        items = json.loads(items_json) if isinstance(items_json, str) else items_json
    except Exception:
        items = []

    # Table rows
    table_rows = ""
    if items:
        for it in items:
            t = it.get('title') or it.get('name', 'Product')
            q = it.get('quantity', 1)
            p = float(it.get('price', 0.0))
            sub = float(it.get('subtotal', p * q))
            table_rows += f"""<tr>
              <td style="padding:10px 12px; border-bottom:1px solid #1e293b; color:#ffffff;">{t}</td>
              <td style="padding:10px 12px; border-bottom:1px solid #1e293b; text-align:center; color:#94a3b8;">{q}</td>
              <td style="padding:10px 12px; border-bottom:1px solid #1e293b; text-align:right; color:#ffffff;">KSh {p:,.2f}</td>
              <td style="padding:10px 12px; border-bottom:1px solid #1e293b; text-align:right; color:#2efa7a; font-weight:bold;">KSh {sub:,.2f}</td>
            </tr>"""
    else:
        summary = _get_val(order, 'items_summary', 'itemsSummary', 'Assorted Reign Goods')
        table_rows = f"""<tr>
          <td colspan="3" style="padding:10px 12px; color:#ffffff;">{summary}</td>
          <td style="padding:10px 12px; text-align:right; color:#2efa7a; font-weight:bold;">KSh {total:,.2f}</td>
        </tr>"""

    return f"""<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <style>
    body {{ margin:0; padding:0; background:#0b0f19; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; color:#f1f5f9; }}
    .card {{ max-width:580px; margin:20px auto; background:#131b2e; border:1px solid #1e293b; border-radius:18px; overflow:hidden; }}
    .header {{ background:linear-gradient(135deg, #10b981 0%, #059669 100%); padding:28px; text-align:center; }}
    .content {{ padding:30px; color:#cbd5e1; font-size:14px; line-height:1.6; }}
    table {{ width:100%; border-collapse:collapse; margin:20px 0; background:#0f172a; border-radius:10px; overflow:hidden; }}
    th {{ background:#1e293b; color:#94a3b8; font-size:12px; text-transform:uppercase; padding:10px 12px; text-align:left; }}
    .total-box {{ background:#0f172a; border:1px solid #22c55e; border-radius:12px; padding:16px; margin-top:20px; }}
    .footer {{ border-top:1px solid #1e293b; padding:18px; text-align:center; font-size:12px; color:#64748b; }}
  </style>
</head>
<body>
  <div style="padding:20px 10px;">
    <div class="card">
      <div class="header">
        <h1 style="margin:0; color:#ffffff; font-size:24px;">Reign Electronics &amp; Mali Mali</h1>
        <div style="color:rgba(255,255,255,0.9); font-size:13px; margin-top:4px;">Official Purchase Receipt &amp; Tax Invoice</div>
      </div>
      <div class="content">
        <p>Dear <strong>{customer}</strong>,</p>
        <p>Thank you for choosing Reign Electronics. Your order has been placed and confirmed.</p>

        <div style="background:#0f172a; border-radius:10px; padding:14px; margin:16px 0; font-size:13px;">
          <div><strong>Receipt #:</strong> #{order_id}</div>
          <div><strong>Payment Method:</strong> {payment_method} ({payment_status})</div>
          <div><strong>Delivery Address:</strong> {address}</div>
        </div>

        <table>
          <thead>
            <tr>
              <th>Item</th>
              <th style="text-align:center;">Qty</th>
              <th style="text-align:right;">Price</th>
              <th style="text-align:right;">Subtotal</th>
            </tr>
          </thead>
          <tbody>
            {table_rows}
          </tbody>
        </table>

        <div class="total-box">
          <div style="display:flex; justify-content:space-between; align-items:center;">
            <span style="font-size:16px; font-weight:bold; color:#ffffff;">Total Paid:</span>
            <span style="font-size:22px; font-weight:800; color:#2efa7a;">KSh {total:,.2f}</span>
          </div>
        </div>

        <p style="margin-top:22px; font-size:13px; color:#94a3b8;">
          All electronics include a <strong>1-Year Manufacturer Warranty</strong> and 7-day money-back guarantee. For queries, contact our customer hotline at <strong>+254 700 000 000</strong>.
        </p>
      </div>
      <div class="footer">
        Reign Electronics Flagship Hub &bull; Posta Road, Molo &bull; Nakuru County, Kenya
      </div>
    </div>
  </div>
</body>
</html>"""

def send_customer_order_receipt(order, async_send=True):
    """Send itemized purchase invoice to the customer's email."""
    to_email = _get_val(order, 'customer_email', 'customerEmail', None) or _get_val(order, 'email', 'email', None)
    if not to_email or '@' not in to_email:
        return False, "No valid customer email"

    order_id = _get_val(order, 'order_id', 'orderId', 'REG-0000')
    total = float(_get_val(order, 'total_amount', 'totalAmount', 0.0) or 0.0)
    subject = f"🧾 [Reign Electronics] Receipt for Order #{order_id}"
    html = generate_customer_receipt_html(order)
    text = f"Your order #{order_id} receipt has been generated. Total: KSh {total:,.2f}."

    if async_send:
        threading.Thread(target=send_email_sync, args=(to_email, subject, html, text), daemon=True).start()
        return True, "Customer receipt queued"
    else:
        return send_email_sync(to_email, subject, html, text)

# =========================================================================
# 5. CUSTOMER DELIVERY ARRIVAL NOTIFICATION
# =========================================================================
def generate_customer_delivery_arrival_html(order):
    """Generate HTML email when courier delivers the products."""
    order_id = _get_val(order, 'order_id', 'orderId', 'REG-0000')
    customer = _get_val(order, 'customer_name', 'customerName', 'Customer')
    address = _get_val(order, 'delivery_address', 'deliveryAddress', 'Your address')
    rider_id = _get_val(order, 'rider_id', 'riderId', 'Reign Courier')

    return f"""<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <style>
    body {{ margin:0; padding:0; background:#0b0f19; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; color:#f1f5f9; }}
    .card {{ max-width:540px; margin:20px auto; background:#131b2e; border:1px solid #1e293b; border-radius:18px; overflow:hidden; }}
    .header {{ background:linear-gradient(135deg, #10b981 0%, #059669 100%); padding:28px; text-align:center; }}
    .content {{ padding:30px; color:#cbd5e1; font-size:14px; line-height:1.6; }}
    .box {{ background:#0f172a; border:1px solid #334155; border-radius:12px; padding:18px; margin:18px 0; text-align:center; }}
  </style>
</head>
<body>
  <div style="padding:20px 10px;">
    <div class="card">
      <div class="header">
        <h1 style="margin:0; color:#ffffff; font-size:24px;">🎉 Package Delivered!</h1>
        <div style="color:rgba(255,255,255,0.9); font-size:13px; margin-top:4px;">Reign Electronics Delivery Confirmation</div>
      </div>
      <div class="content">
        <p>Hello <strong>{customer}</strong>,</p>
        <p>Great news! Your package for order <strong>#{order_id}</strong> has been successfully delivered to <strong>{address}</strong> by courier {rider_id}.</p>

        <div class="box">
          <div style="font-size:32px; margin-bottom:8px;">📦 ✅</div>
          <div style="font-size:16px; font-weight:bold; color:#2efa7a;">Delivery Completed Successfully</div>
          <div style="font-size:12px; color:#94a3b8; margin-top:4px;">Delivered by Reign Courier {rider_id}</div>
        </div>

        <p><strong>Warranty &amp; Support:</strong></p>
        <p style="font-size:13px; color:#94a3b8;">
          Please retain your digital receipt. In case of any technical defects or questions about product operation, visit our flagship depot at Posta Road, Molo, or call our direct helpline at <strong>+254 700 000 000</strong>.
        </p>

        <p style="margin-top:24px;">Enjoy your new electronics &amp; household essentials!</p>
      </div>
      <div style="border-top:1px solid #1e293b; padding:16px; text-align:center; font-size:12px; color:#64748b;">
        Reign Electronics &amp; Mali Mali &bull; Nakuru County, Kenya
      </div>
    </div>
  </div>
</body>
</html>"""

def send_customer_delivery_arrival(order, async_send=True):
    """Notify customer their goods have arrived."""
    to_email = _get_val(order, 'customer_email', 'customerEmail', None) or _get_val(order, 'email', 'email', None)
    if not to_email or '@' not in to_email:
        return False, "No valid customer email"

    order_id = _get_val(order, 'order_id', 'orderId', 'REG-0000')
    subject = f"🎉 [DELIVERED] Your Reign Electronics Package Has Arrived! (#{order_id})"
    html = generate_customer_delivery_arrival_html(order)
    text = f"Your order #{order_id} has been delivered by Reign Logistics."

    if async_send:
        threading.Thread(target=send_email_sync, args=(to_email, subject, html, text), daemon=True).start()
        return True, "Arrival email queued"
    else:
        return send_email_sync(to_email, subject, html, text)

# =========================================================================
# 5. STAFF ACCOUNT PROVISIONING EMAIL
# =========================================================================
def send_staff_account_created(name, email, role, password, async_send=True):
    """Notify newly created staff member of their account credentials."""
    if not email or '@' not in email:
        return False, "No valid staff email"

    subject = f"🔐 Your Reign Electronics Staff Account Credentials ({role})"
    html = f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <style>
    body {{ margin:0; padding:0; background:#0b0f19; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; color:#f1f5f9; }}
    .card {{ max-width:540px; margin:20px auto; background:#131b2e; border:1px solid #1e293b; border-radius:18px; overflow:hidden; }}
    .header {{ background:linear-gradient(135deg, #f59e0b 0%, #d97706 100%); padding:28px; text-align:center; }}
    .content {{ padding:30px; color:#cbd5e1; font-size:14px; line-height:1.6; }}
    .creds-box {{ background:#0f172a; border:1px solid #334155; border-radius:12px; padding:18px; margin:18px 0; }}
    .row {{ display:flex; justify-content:space-between; margin-bottom:8px; font-size:13px; }}
    .label {{ color:#94a3b8; }}
    .val {{ font-weight:bold; color:#f8fafc; }}
  </style>
</head>
<body>
  <div style="padding:20px 10px;">
    <div class="card">
      <div class="header">
        <h1 style="margin:0; color:#0b0f19; font-size:24px;">🔐 Staff Account Provisioned</h1>
        <div style="color:rgba(11,15,25,0.85); font-size:13px; margin-top:4px; font-weight:bold;">Reign Backoffice &amp; Admin Suite</div>
      </div>
      <div class="content">
        <p>Hello <strong>{name}</strong>,</p>
        <p>The Super Administrator has created a staff account for you with backoffice operational access.</p>
        <div class="creds-box">
          <table style="width:100%; border-collapse:collapse; color:#f8fafc; font-size:14px;">
            <tr><td style="padding:6px 0; color:#94a3b8;">Assigned Role:</td><td style="padding:6px 0; font-weight:bold; color:#f59e0b;">{role}</td></tr>
            <tr><td style="padding:6px 0; color:#94a3b8;">Login Identifier:</td><td style="padding:6px 0; font-weight:bold;">{email}</td></tr>
            <tr><td style="padding:6px 0; color:#94a3b8;">Initial Password:</td><td style="padding:6px 0; font-weight:bold; color:#10b981; font-family:monospace; font-size:15px;">{password}</td></tr>
            <tr><td style="padding:6px 0; color:#94a3b8;">Account Status:</td><td style="padding:6px 0; font-weight:bold; color:#10b981;">ACTIVE</td></tr>
          </table>
        </div>
        <p><strong>Security Notice:</strong></p>
        <p style="font-size:13px; color:#94a3b8;">
          Two-Step Verification (2FA) is automatically enforced for all administrative personnel. When signing in to the <strong>Reign Admin Android App</strong> or web portal, a 6-digit verification code will be sent to this email address.
        </p>
        <p style="margin-top:20px;">Welcome to the Reign Electronics operations team!</p>
      </div>
      <div style="border-top:1px solid #1e293b; padding:16px; text-align:center; font-size:12px; color:#64748b;">
        Reign Electronics &amp; Mali Mali &bull; Nakuru County, Kenya
      </div>
    </div>
  </div>
</body>
</html>"""
    text = f"Your Reign Electronics staff account ({role}) has been created.\nEmail: {email}\nInitial Password: {password}\nStatus: ACTIVE\nTwo-factor verification will be required upon sign in."

    if async_send:
        threading.Thread(target=send_email_sync, args=(email, subject, html, text), daemon=True).start()
        return True, "Staff credentials email queued"
    else:
        return send_email_sync(email, subject, html, text)

# =========================================================================
# 6. MARKETING & FLASH SALE BROADCAST EMAILS
# =========================================================================
def generate_marketing_campaign_html(campaign_type, title, message, product_info=None, discount_text=None, cta_url="https://reignshop.com"):
    is_flash_sale = campaign_type == 'flash_sale'
    banner_color = "linear-gradient(135deg, #ef4444 0%, #dc2626 100%)" if is_flash_sale else "linear-gradient(135deg, #1e3a8a 0%, #2563eb 100%)"
    badge_tag = "⚡ FLASH SALE NOW LIVE" if is_flash_sale else ("🚀 NEW ARRIVAL IN STORE" if campaign_type == 'new_product' else "📢 EXCLUSIVE CUSTOMER UPDATE")
    badge_bg = "#fef2f2" if is_flash_sale else "#eff6ff"
    badge_color = "#dc2626" if is_flash_sale else "#1d4ed8"

    prod_html = ""
    if product_info:
        p_name = product_info.get('title') or product_info.get('name') or 'Featured Item'
        p_price = float(product_info.get('price') or 0)
        p_orig = float(product_info.get('originalPrice') or 0) if product_info.get('originalPrice') else None
        p_img = product_info.get('image') or product_info.get('imageUrl') or 'https://images.unsplash.com/photo-1550009158-9ebf69173e03?auto=format&fit=crop&w=400&q=80'
        p_desc = product_info.get('shortDescription') or product_info.get('description') or ''
        
        orig_html = f"""<span style="text-decoration:line-through; color:#94a3b8; font-size:14px; margin-left:8px;">KSh {p_orig:,.0f}</span>""" if p_orig and p_orig > p_price else ""
        discount_badge_html = f"""<span style="background:#fee2e2; color:#ef4444; font-size:12px; font-weight:bold; padding:3px 8px; border-radius:6px; margin-left:8px;">{discount_text}</span>""" if discount_text else ""

        prod_html = f"""
        <div style="background:#ffffff; border:1px solid #e2e8f0; border-radius:14px; padding:18px; margin:22px 0; text-align:center; box-shadow:0 4px 15px rgba(0,0,0,0.05);">
          <img src="{p_img}" alt="{p_name}" style="max-height:220px; max-width:100%; border-radius:10px; object-fit:cover; margin-bottom:14px;">
          <h3 style="margin:0 0 8px 0; color:#0f172a; font-size:18px;">{p_name}</h3>
          <p style="margin:0 0 14px 0; color:#64748b; font-size:13px; line-height:1.5;">{p_desc[:120]}...</p>
          <div style="margin-bottom:18px;">
            <span style="font-size:22px; font-weight:800; color:#1e3a8a;">KSh {p_price:,.0f}</span>
            {orig_html}
            {discount_badge_html}
          </div>
          <a href="{cta_url}" style="display:inline-block; background:#1e3a8a; color:#ffffff; font-weight:bold; padding:12px 28px; border-radius:999px; text-decoration:none; font-size:14px; box-shadow:0 4px 12px rgba(30,58,138,0.3);">
            Order Now at Reign Shop &rarr;
          </a>
        </div>
        """

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <style>
    body {{ margin:0; padding:0; background:#f1f5f9; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif; color:#0f172a; }}
    .container {{ max-width:580px; margin:20px auto; background:#ffffff; border-radius:18px; overflow:hidden; border:1px solid #e2e8f0; box-shadow:0 10px 25px rgba(0,0,0,0.05); }}
    .hero {{ background:{banner_color}; padding:32px 24px; text-align:center; color:#ffffff; }}
    .body {{ padding:28px 24px; font-size:14px; line-height:1.6; color:#334155; }}
  </style>
</head>
<body>
  <div style="padding:20px 10px;">
    <div class="container">
      <div class="hero">
        <div style="display:inline-block; background:rgba(255,255,255,0.2); backdrop-filter:blur(5px); color:#ffffff; font-size:11px; font-weight:bold; letter-spacing:1px; padding:4px 12px; border-radius:999px; margin-bottom:12px;">
          {badge_tag}
        </div>
        <h1 style="margin:0; font-size:24px; font-weight:800; line-height:1.3;">{title}</h1>
        <div style="font-size:13px; opacity:0.9; margin-top:6px;">Reign Electronics &amp; Mali Mali &bull; Flagship Customer Special</div>
      </div>
      <div class="body">
        <p style="font-size:15px; margin-top:0;">Hello valued customer,</p>
        <p>{message or ("We're thrilled to introduce our latest flagship deal and new inventory at unbeatable prices. Check out the highlights below:")}</p>
        
        {prod_html}

        <div style="background:#f8fafc; border-left:4px solid #1e3a8a; border-radius:4px; padding:12px 16px; margin:20px 0; font-size:13px; color:#475569;">
          <strong>⭐ Earn Loyalty Rewards:</strong> Remember that you earn VIP loyalty points on every purchase, and points can be redeemed directly for instant checkout discounts!
        </div>

        <div style="text-align:center; margin-top:24px;">
          <a href="{cta_url}" style="display:inline-block; background:#f59e0b; color:#0f172a; font-weight:bold; padding:10px 24px; border-radius:8px; text-decoration:none; font-size:13.5px;">
            Visit Full Store Catalog &rarr;
          </a>
        </div>
      </div>
      <div style="background:#f8fafc; border-top:1px solid #e2e8f0; padding:18px; text-align:center; font-size:12px; color:#94a3b8;">
        Reign Electronics &amp; Mali Mali &bull; Posta Road, Molo, Kenya<br>
        Fast Doorstep Delivery &bull; Real M-Pesa Express &bull; Genuine Warranty
      </div>
    </div>
  </div>
</body>
</html>"""

def send_marketing_campaign_email(recipient_emails, campaign_type, title, message, product_info=None, discount_text=None, cta_url="https://reignshop.com", async_send=True):
    """
    Broadcast an email campaign to multiple customer email addresses.
    """
    if not recipient_emails:
        return 0

    html = generate_marketing_campaign_html(campaign_type, title, message, product_info, discount_text, cta_url)
    text = f"{title}\n\n{message}\n\nVisit store: {cta_url}"

    def _broadcast_loop():
        count = 0
        for email in recipient_emails:
            if not email or '@' not in email:
                continue
            try:
                send_email_sync(to_email=email, subject=title, html_content=html, text_content=text)
                count += 1
            except Exception as e:
                _safe_print(f"[MARKETING-MAIL] Failed sending to {email}: {e}")
        _safe_print(f"[MARKETING-MAIL] Broadcast complete: Sent {count} emails.")

    if async_send:
        threading.Thread(target=_broadcast_loop, daemon=True).start()
        return len(recipient_emails)
    else:
        _broadcast_loop()
        return len(recipient_emails)


