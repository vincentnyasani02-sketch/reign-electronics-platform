import os
import smtplib
import logging
import threading
from email.mime.multipart import MIMEMultipart
from email.mime.text import MIMEText

logger = logging.getLogger("ReignEmailService")

def get_smtp_config():
    """Retrieve SMTP configuration from environment variables."""
    return {
        "server": os.getenv("MAIL_SERVER", "smtp.gmail.com").strip(),
        "port": int(os.getenv("MAIL_PORT", "587")),
        "use_tls": os.getenv("MAIL_USE_TLS", "True").lower() in ("true", "1", "yes"),
        "use_ssl": os.getenv("MAIL_USE_SSL", "False").lower() in ("true", "1", "yes"),
        "username": os.getenv("MAIL_USERNAME", "").strip(),
        "password": os.getenv("MAIL_PASSWORD", "").strip(),
        "default_sender": os.getenv("MAIL_DEFAULT_SENDER", "").strip() or os.getenv("MAIL_USERNAME", "").strip(),
        "sender_name": os.getenv("MAIL_SENDER_NAME", "Reign Electronics & Mali Mali").strip()
    }

def generate_2fa_html(recipient_name, otp_code, purpose="Two-Factor Authentication", expires_in_minutes=5):
    """Generate a high-end, responsive HTML email for 2FA security codes."""
    formatted_code = " ".join(list(str(otp_code)))
    display_name = recipient_name if recipient_name and recipient_name != "None" else "Valued Staff Member"

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Your Reign Security Verification Code</title>
  <style>
    body {{
      margin: 0;
      padding: 0;
      background-color: #0b0f19;
      font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
      color: #f1f5f9;
    }}
    .email-wrapper {{
      width: 100%;
      background-color: #0b0f19;
      padding: 30px 15px;
      box-sizing: border-box;
    }}
    .email-container {{
      max-width: 540px;
      margin: 0 auto;
      background: #131b2e;
      border: 1px solid rgba(255, 255, 255, 0.1);
      border-radius: 20px;
      overflow: hidden;
      box-shadow: 0 20px 40px rgba(0, 0, 0, 0.6);
    }}
    .email-header {{
      background: linear-gradient(135deg, #ff6b00 0%, #ff8800 100%);
      padding: 28px 30px;
      text-align: center;
    }}
    .brand-title {{
      color: #ffffff;
      font-size: 22px;
      font-weight: 800;
      letter-spacing: -0.5px;
      margin: 0;
    }}
    .brand-sub {{
      color: rgba(255, 255, 255, 0.88);
      font-size: 13px;
      margin-top: 4px;
      font-weight: 500;
    }}
    .email-body {{
      padding: 34px 30px;
      color: #cbd5e1;
      font-size: 15px;
      line-height: 1.6;
    }}
    .greeting {{
      font-size: 17px;
      font-weight: 700;
      color: #ffffff;
      margin-bottom: 12px;
    }}
    .code-box-container {{
      margin: 26px 0;
      text-align: center;
    }}
    .code-box {{
      display: inline-block;
      background: #0f172a;
      border: 2px dashed #ff6b00;
      border-radius: 14px;
      padding: 16px 28px;
      color: #ff8800;
      font-size: 34px;
      font-weight: 800;
      letter-spacing: 10px;
      font-family: 'Courier New', Courier, monospace;
      text-shadow: 0 0 15px rgba(255, 107, 0, 0.3);
    }}
    .expiry-note {{
      font-size: 13px;
      color: #94a3b8;
      margin-top: 8px;
      text-align: center;
    }}
    .security-notice {{
      background: rgba(239, 68, 68, 0.08);
      border-left: 4px solid #ef4444;
      border-radius: 8px;
      padding: 12px 16px;
      font-size: 13px;
      color: #fca5a5;
      margin-top: 24px;
    }}
    .email-footer {{
      border-top: 1px solid rgba(255, 255, 255, 0.06);
      padding: 22px 30px;
      text-align: center;
      font-size: 12px;
      color: #64748b;
      background: #0d1322;
    }}
    .footer-links {{
      margin-top: 6px;
      color: #94a3b8;
    }}
  </style>
</head>
<body>
  <div class="email-wrapper">
    <div class="email-container">
      <div class="email-header">
        <h1 class="brand-title">Reign Electronics &amp; Mali Mali</h1>
        <div class="brand-sub">Enterprise Security &amp; Identity Verification</div>
      </div>
      <div class="email-body">
        <div class="greeting">Hello {display_name},</div>
        <p>A sign-in attempt was detected for your account requiring <strong>{purpose}</strong>.</p>
        <p>Please enter the following 6-digit security verification code to authorize access:</p>
        
        <div class="code-box-container">
          <div class="code-box">{otp_code}</div>
          <div class="expiry-note">⏱ This code is valid for <strong>{expires_in_minutes} minutes</strong>. Do not share it with anyone.</div>
        </div>

        <div class="security-notice">
          <strong>Security Warning:</strong> If you did not initiate this login request, please disregard this email and change your account password immediately to safeguard your backoffice access.
        </div>
      </div>
      <div class="email-footer">
        <div>Reign Electronics &amp; Mali Mali Nakuru &bull; Molo Town Branch &bull; Kenya</div>
        <div class="footer-links">Unified Commerce &bull; Point of Sale &bull; Delivery Telemetry</div>
      </div>
    </div>
  </div>
</body>
</html>"""

def send_email_sync(to_email, subject, html_content, text_content=None):
    """
    Synchronously send an email using SMTP.
    Returns (success: bool, message: str)
    """
    config = get_smtp_config()
    sender_addr = config["default_sender"]
    sender_name = config["sender_name"]
    username = config["username"]
    password = config["password"]
    server_host = config["server"]
    server_port = config["port"]

    if not sender_addr or not username or not password:
        msg = f"[EMAIL-SIMULATION] SMTP not fully configured in .env (MAIL_USERNAME/MAIL_PASSWORD empty). Code not dispatched via network for {to_email}."
        logger.warning(msg)
        print(f"[REIGN-EMAIL] {msg}")
        return False, "SMTP credentials missing in .env. Please set MAIL_USERNAME and MAIL_PASSWORD."

    try:
        msg = MIMEMultipart("alternative")
        msg["Subject"] = subject
        msg["From"] = f"{sender_name} <{sender_addr}>"
        msg["To"] = to_email

        if not text_content:
            text_content = f"Your Reign Electronics verification code is in this email. Please open in an HTML compatible mail client."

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

        logger.info(f"Successfully sent security code email to {to_email}")
        print(f"[REIGN-EMAIL-SUCCESS] Verification email dispatched to {to_email} via {server_host}:{server_port}")
        return True, "Email dispatched successfully"

    except Exception as e:
        err_msg = f"Failed to send email to {to_email}: {str(e)}"
        logger.error(err_msg)
        print(f"[REIGN-EMAIL-ERROR] {err_msg}")
        return False, err_msg

def send_2fa_email(to_email, recipient_name, otp_code, purpose="Two-Factor Authentication", async_send=False):
    """
    Send a 2FA code email to the specified recipient.
    If async_send is True, dispatches in a background thread so the HTTP request completes instantly.
    """
    subject = f"🔐 [Reign Electronics] Your 2-Step Verification Code: {otp_code}"
    html = generate_2fa_html(recipient_name, otp_code, purpose=purpose)
    text = f"Your Reign Electronics {purpose} security code is: {otp_code}. It expires in 5 minutes."

    if async_send:
        thread = threading.Thread(
            target=send_email_sync,
            args=(to_email, subject, html, text),
            daemon=True
        )
        thread.start()
        return True, "Email dispatch initiated asynchronously"
    else:
        return send_email_sync(to_email, subject, html, text)
