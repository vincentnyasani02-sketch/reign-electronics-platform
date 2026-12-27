package com.reign.electronics.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import com.reign.electronics.data.model.Order
import com.reign.electronics.data.model.RepairTicket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReceiptPrinterHelper {

    /**
     * Prints an official Reign Electronics Order Receipt / Tax Invoice.
     * Compatible with Android Print Framework:
     * - Physical ESC/POS Bluetooth / WiFi thermal receipt printers
     * - Standard desktop printers (A4 / Letter)
     * - "Save as PDF" to phone storage or Google Drive
     */
    fun printOrderReceipt(context: Context, order: Order) {
        val activity = context as? Activity
        if (activity == null) {
            Toast.makeText(context, "Cannot initialize printer outside activity context", Toast.LENGTH_SHORT).show()
            return
        }

        activity.runOnUiThread {
            try {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager == null) {
                    Toast.makeText(context, "Print service is not available on this device", Toast.LENGTH_SHORT).show()
                    return@runOnUiThread
                }

                val htmlContent = generateOrderReceiptHtml(order)
                val webView = WebView(context)
                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        val jobName = "Reign_Receipt_${order.orderId}"
                        val printAdapter = webView.createPrintDocumentAdapter(jobName)
                        val printAttributes = PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                            .build()

                        printManager.print(jobName, printAdapter, printAttributes)
                    }
                }

                webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
            } catch (e: Exception) {
                Toast.makeText(context, "Print failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Prints a certified Device Diagnostic & Repair Intake Receipt.
     */
    fun printRepairReceipt(context: Context, ticket: RepairTicket) {
        val activity = context as? Activity
        if (activity == null) {
            Toast.makeText(context, "Cannot initialize printer outside activity context", Toast.LENGTH_SHORT).show()
            return
        }

        activity.runOnUiThread {
            try {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager == null) {
                    Toast.makeText(context, "Print service is not available on this device", Toast.LENGTH_SHORT).show()
                    return@runOnUiThread
                }

                val htmlContent = generateRepairReceiptHtml(ticket)
                val webView = WebView(context)
                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        val jobName = "Reign_Repair_Receipt_${ticket.ticketId}"
                        val printAdapter = webView.createPrintDocumentAdapter(jobName)
                        val printAttributes = PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                            .build()

                        printManager.print(jobName, printAdapter, printAttributes)
                    }
                }

                webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
            } catch (e: Exception) {
                Toast.makeText(context, "Print failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Shares a clean digital copy of the order receipt via WhatsApp, SMS, Email, etc.
     */
    fun shareOrderReceipt(context: Context, order: Order) {
        val itemsText = if (order.items.isNotEmpty()) {
            order.items.joinToString("\n") {
                " • ${it.product.title} (x${it.quantity}) - KSh %,d".format((it.product.price * it.quantity).toInt())
            }
        } else {
            " • Assorted Goods / Goods Ordered"
        }

        val shareText = """
            🧾 *REIGN ELECTRONICS & MALI MALI*
            *OFFICIAL PURCHASE RECEIPT*
            ────────────────────────────
            *Order #:* ${order.orderId}
            *Date:* ${if (order.dateCreated.isNotBlank()) order.dateCreated else SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())}
            *Customer:* ${order.customerName}
            *Contact:* ${order.customerPhone}
            *Delivery:* ${order.deliveryAddress.ifBlank { "Doorstep / Flagship Pickup" }}
            
            *ITEMS:*
            $itemsText
            
            *PAYMENT SUMMARY:*
            Subtotal: KSh %,d
            Delivery Fee: ${if (order.deliveryFee == 0.0) "FREE" else "KSh %,d".format(order.deliveryFee.toInt())}
            *TOTAL PAID:* *KSh %,d*
            Payment Method: ${order.paymentMethod}
            Payment Status: ${order.paymentStatus}
            ────────────────────────────
            ✅ Genuine 1-Year Reign Store Warranty
            🌐 www.reignshop.com | 📞 +254 712 345 678
            _Thank you for choosing Reign Electronics!_
        """.trimIndent()

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Receipt for Order #${order.orderId}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share Receipt Via"))
    }

    /**
     * Shares repair ticket diagnostic summary.
     */
    fun shareRepairTicket(context: Context, ticket: RepairTicket) {
        val shareText = """
            🔧 *REIGN CARE & REPAIR LAB*
            *DEVICE INTAKE & DIAGNOSTIC RECEIPT*
            ────────────────────────────
            *Ticket #:* ${ticket.ticketId}
            *Customer:* ${ticket.customerName}
            *Phone:* ${ticket.phone}
            *Device:* ${ticket.deviceName}
            *Reported Fault:* ${ticket.issueDescription}
            *Status:* ${ticket.stage.displayName}
            *Intake Method:* ${ticket.intakeMethod.badge}
            *Estimated Cost:* KSh %,d
            *Est. Completion:* ${ticket.estimatedCompletionDate}
            ────────────────────────────
            📍 Reign Flagship Hub: 48 Tech Ave / Posta Rd
            📞 Support: +254 712 345 678
            Track online in Reign Mobile App anytime!
        """.trimIndent()

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Repair Diagnostic #${ticket.ticketId}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share Repair Receipt Via"))
    }

    private fun generateOrderReceiptHtml(order: Order): String {
        val dateStr = if (order.dateCreated.isNotBlank()) {
            order.dateCreated
        } else {
            SimpleDateFormat("EEE, dd MMM yyyy • HH:mm:ss", Locale.getDefault()).format(Date())
        }

        val itemsHtml = StringBuilder()
        var subtotalCalc = 0.0
        if (order.items.isNotEmpty()) {
            for (item in order.items) {
                val rowTotal = item.product.price * item.quantity
                subtotalCalc += rowTotal
                itemsHtml.append("""
                    <tr>
                        <td style="padding: 7px 4px; border-bottom: 1px dashed #e2e8f0; font-size: 12px; color: #1e293b;">
                            <b>${escapeHtml(item.product.title)}</b><br/>
                            <span style="font-size: 10px; color: #64748b;">${escapeHtml(item.product.category)}</span>
                        </td>
                        <td style="padding: 7px 4px; border-bottom: 1px dashed #e2e8f0; text-align: center; font-size: 12px; color: #1e293b;">
                            ${item.quantity}
                        </td>
                        <td style="padding: 7px 4px; border-bottom: 1px dashed #e2e8f0; text-align: right; font-size: 12px; color: #1e293b;">
                            KSh %,d
                        </td>
                        <td style="padding: 7px 4px; border-bottom: 1px dashed #e2e8f0; text-align: right; font-size: 12px; font-weight: bold; color: #0f172a;">
                            KSh %,d
                        </td>
                    </tr>
                """.format(item.product.price.toInt(), rowTotal.toInt()))
            }
        } else {
            val total = order.totalAmount
            itemsHtml.append("""
                <tr>
                    <td style="padding: 7px 4px; border-bottom: 1px dashed #e2e8f0; font-size: 12px; color: #1e293b;">
                        <b>${escapeHtml(order.itemsSummary.ifBlank { "Reign Express Goods / Devices" })}</b>
                    </td>
                    <td style="padding: 7px 4px; border-bottom: 1px dashed #e2e8f0; text-align: center; font-size: 12px; color: #1e293b;">1</td>
                    <td style="padding: 7px 4px; border-bottom: 1px dashed #e2e8f0; text-align: right; font-size: 12px; color: #1e293b;">KSh %,d</td>
                    <td style="padding: 7px 4px; border-bottom: 1px dashed #e2e8f0; text-align: right; font-size: 12px; font-weight: bold; color: #0f172a;">KSh %,d</td>
                </tr>
            """.format(total.toInt(), total.toInt()))
            subtotalCalc = total
        }

        val totalAmount = order.totalAmount
        val deliveryFee = order.deliveryFee
        val vatAmount = (totalAmount * 0.16) / 1.16

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8"/>
                <title>Receipt - ${order.orderId}</title>
                <style>
                    @page {
                        size: 80mm auto;
                        margin: 0;
                    }
                    body {
                        font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif;
                        margin: 0;
                        padding: 16px;
                        background: #ffffff;
                        color: #0f172a;
                        font-size: 12px;
                        line-height: 1.4;
                    }
                    .receipt-box {
                        max-width: 480px;
                        margin: 0 auto;
                        border: 1px solid #e2e8f0;
                        border-radius: 10px;
                        padding: 18px;
                        box-shadow: 0 4px 6px rgba(0,0,0,0.05);
                    }
                    .header {
                        text-align: center;
                        border-bottom: 2px dashed #cbd5e1;
                        padding-bottom: 14px;
                        margin-bottom: 12px;
                    }
                    .logo-title {
                        font-size: 20px;
                        font-weight: 900;
                        color: #f68b1e;
                        letter-spacing: 0.5px;
                        margin-bottom: 3px;
                    }
                    .tagline {
                        font-size: 10px;
                        font-weight: 700;
                        color: #475569;
                        text-transform: uppercase;
                        letter-spacing: 1px;
                        margin-bottom: 4px;
                    }
                    .store-info {
                        font-size: 10.5px;
                        color: #64748b;
                        line-height: 1.35;
                    }
                    .meta-grid {
                        display: grid;
                        grid-template-columns: 1fr 1fr;
                        gap: 4px;
                        font-size: 11px;
                        background: #f8fafc;
                        border: 1px solid #e2e8f0;
                        border-radius: 6px;
                        padding: 8px 10px;
                        margin-bottom: 12px;
                    }
                    .meta-label {
                        color: #64748b;
                    }
                    .meta-value {
                        color: #0f172a;
                        font-weight: 700;
                    }
                    table {
                        width: 100%;
                        border-collapse: collapse;
                        margin-bottom: 12px;
                    }
                    th {
                        background: #f1f5f9;
                        color: #334155;
                        font-size: 11px;
                        padding: 6px 4px;
                        text-align: left;
                        border-bottom: 1px solid #cbd5e1;
                    }
                    .totals-table td {
                        padding: 3px 0;
                        font-size: 12px;
                    }
                    .grand-total {
                        font-size: 17px;
                        font-weight: 900;
                        color: #f68b1e;
                        border-top: 2px solid #0f172a;
                        border-bottom: 2px solid #0f172a;
                        padding: 6px 0;
                    }
                    .paid-stamp {
                        display: inline-block;
                        border: 2px solid #16a34a;
                        color: #16a34a;
                        padding: 3px 12px;
                        border-radius: 6px;
                        font-weight: 900;
                        font-size: 13px;
                        letter-spacing: 1.5px;
                        text-transform: uppercase;
                        transform: rotate(-3deg);
                        margin: 10px 0;
                    }
                    .barcode {
                        text-align: center;
                        font-family: 'Courier New', Courier, monospace;
                        font-size: 16px;
                        letter-spacing: 4px;
                        font-weight: bold;
                        background: #000;
                        color: #fff;
                        padding: 6px 12px;
                        border-radius: 4px;
                        display: inline-block;
                        margin: 8px 0;
                    }
                    .footer {
                        text-align: center;
                        font-size: 10px;
                        color: #64748b;
                        border-top: 1px dashed #cbd5e1;
                        padding-top: 10px;
                        margin-top: 10px;
                        line-height: 1.4;
                    }
                </style>
            </head>
            <body>
                <div class="receipt-box">
                    <div class="header">
                        <div class="logo-title">⚡ REIGN ELECTRONICS</div>
                        <div class="tagline">Mali Mali • TechCare • LPG Express</div>
                        <div class="store-info">
                            Flagship Hub: 48 Tech Ave / Posta Rd, Molo & Nairobi CBD<br/>
                            Tel: +254 712 345 678 | Email: sales@reignshop.com<br/>
                            KRA PIN: P051283921Z • VAT Registered
                        </div>
                    </div>

                    <div style="text-align: center; margin-bottom: 8px;">
                        <span style="font-size: 13px; font-weight: 900; letter-spacing: 0.5px; background: #0f172a; color: #fff; padding: 3px 10px; border-radius: 4px;">
                            TAX INVOICE / SALES RECEIPT
                        </span>
                    </div>

                    <div class="meta-grid">
                        <div><span class="meta-label">Receipt #:</span> <span class="meta-value">${escapeHtml(order.orderId)}</span></div>
                        <div style="text-align: right;"><span class="meta-label">Date:</span> <span class="meta-value">${dateStr.take(16)}</span></div>
                        <div><span class="meta-label">Customer:</span> <span class="meta-value">${escapeHtml(order.customerName)}</span></div>
                        <div style="text-align: right;"><span class="meta-label">Phone:</span> <span class="meta-value">${escapeHtml(order.customerPhone)}</span></div>
                        <div style="grid-column: span 2;"><span class="meta-label">Destination:</span> <span class="meta-value">${escapeHtml(order.deliveryAddress.ifBlank { "Store Pickup / Customer Address" })}</span></div>
                    </div>

                    <table>
                        <thead>
                            <tr>
                                <th>Item Description</th>
                                <th style="text-align: center; width: 35px;">Qty</th>
                                <th style="text-align: right; width: 65px;">Price</th>
                                <th style="text-align: right; width: 75px;">Amount</th>
                            </tr>
                        </thead>
                        <tbody>
                            $itemsHtml
                        </tbody>
                    </table>

                    <table class="totals-table">
                        <tr>
                            <td style="color: #64748b;">Subtotal</td>
                            <td style="text-align: right; font-weight: bold;">KSh %,d</td>
                        </tr>
                        <tr>
                            <td style="color: #64748b;">16% VAT (Inclusive)</td>
                            <td style="text-align: right; color: #64748b;">KSh %,d</td>
                        </tr>
                        <tr>
                            <td style="color: #64748b;">Delivery / Shipping Fee (${escapeHtml(order.deliveryMethod)})</td>
                            <td style="text-align: right; font-weight: bold; color: ${if (deliveryFee == 0.0) "#16a34a" else "#0f172a"};">
                                ${if (deliveryFee == 0.0) "FREE" else "KSh %,d".format(deliveryFee.toInt())}
                            </td>
                        </tr>
                        <tr class="grand-total">
                            <td>TOTAL PAYABLE</td>
                            <td style="text-align: right;">KSh %,d</td>
                        </tr>
                    </table>

                    <div style="text-align: center; margin-top: 10px;">
                        <div class="paid-stamp">PAID • ${escapeHtml(order.paymentMethod.take(24))}</div><br/>
                        <div class="barcode">||| | |||| | |||||| | |||</div><br/>
                        <span style="font-size: 9.5px; color: #64748b; font-family: monospace;">AUTH VERIFY: ${escapeHtml(order.orderId)}-OK</span>
                    </div>

                    <div class="footer">
                        <b>WARRANTY & RETURN POLICY:</b><br/>
                        • 1-Year Official Manufacturer & Store Warranty on Electronics.<br/>
                        • 7-Day Easy Replacement for unopened/defective items with receipt.<br/>
                        • Track orders live on Reign Customer Android App.<br/>
                        <br/>
                        <b>Thank you for shopping with Reign Electronics!</b>
                    </div>
                </div>
            </body>
            </html>
        """.format(
            subtotalCalc.toInt(),
            vatAmount.toInt(),
            totalAmount.toInt()
        )
    }

    private fun generateRepairReceiptHtml(ticket: RepairTicket): String {
        val dateStr = if (ticket.dateCreated.isNotBlank()) ticket.dateCreated else SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8"/>
                <title>Repair Intake - ${ticket.ticketId}</title>
                <style>
                    @page { size: 80mm auto; margin: 0; }
                    body {
                        font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif;
                        margin: 0; padding: 16px; background: #fff; color: #0f172a; font-size: 12px;
                    }
                    .receipt-box {
                        max-width: 480px; margin: 0 auto; border: 1px solid #e2e8f0; border-radius: 10px; padding: 18px;
                    }
                    .header {
                        text-align: center; border-bottom: 2px dashed #cbd5e1; padding-bottom: 12px; margin-bottom: 12px;
                    }
                    .logo { font-size: 20px; font-weight: 900; color: #f68b1e; }
                    .info { font-size: 10.5px; color: #64748b; margin-top: 4px; }
                    .badge {
                        display: inline-block; background: #0f172a; color: #fff; padding: 3px 10px; border-radius: 4px; font-weight: bold; font-size: 11px;
                    }
                    .section {
                        background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 6px; padding: 10px; margin-bottom: 10px;
                    }
                    .row { display: flex; justify-content: space-between; margin-bottom: 4px; font-size: 11.5px; }
                    .row b { color: #0f172a; }
                    .footer { text-align: center; font-size: 10px; color: #64748b; border-top: 1px dashed #cbd5e1; padding-top: 10px; }
                </style>
            </head>
            <body>
                <div class="receipt-box">
                    <div class="header">
                        <div class="logo">🔧 REIGN CARE & REPAIR LAB</div>
                        <div style="font-size: 11px; font-weight: bold; color: #334155;">HARDWARE DIAGNOSTICS & REPAIR INTAKE</div>
                        <div class="info">48 Tech Ave Flagship Hub • Tel: +254 712 345 678</div>
                    </div>

                    <div style="text-align: center; margin-bottom: 10px;">
                        <span class="badge">INTAKE TICKET #${ticket.ticketId}</span>
                    </div>

                    <div class="section">
                        <div class="row"><span>Intake Date:</span><b>$dateStr</b></div>
                        <div class="row"><span>Customer:</span><b>${escapeHtml(ticket.customerName)}</b></div>
                        <div class="row"><span>Contact Phone:</span><b>${escapeHtml(ticket.phone)}</b></div>
                        <div class="row"><span>Device Model:</span><b style="color: #f68b1e;">${escapeHtml(ticket.deviceName)}</b></div>
                        <div class="row"><span>Handover Method:</span><b>${escapeHtml(ticket.intakeMethod.badge)}</b></div>
                        ${if (ticket.pickupAddress.isNotBlank()) "<div class='row'><span>Doorstep Addr:</span><b>${escapeHtml(ticket.pickupAddress)}</b></div>" else ""}
                    </div>

                    <div class="section">
                        <div style="font-weight: bold; color: #475569; font-size: 10.5px; text-transform: uppercase;">Reported Problem & Fault:</div>
                        <div style="font-size: 12px; color: #0f172a; font-style: italic; margin-top: 4px;">"${escapeHtml(ticket.issueDescription)}"</div>
                    </div>

                    <div class="section">
                        <div class="row"><span>Assigned Lab Tech:</span><b>${escapeHtml(ticket.technicianName)}</b></div>
                        <div class="row"><span>Diagnostic Status:</span><b style="color: #16a34a;">${escapeHtml(ticket.stage.displayName)}</b></div>
                        <div class="row"><span>Est. Repair Cost:</span><b>KSh %,d</b></div>
                        <div class="row"><span>Est. Completion:</span><b>${escapeHtml(ticket.estimatedCompletionDate)}</b></div>
                    </div>

                    <div class="footer">
                        <b>CUSTOMER INTAKE NOTICE:</b><br/>
                        • Please present this intake receipt upon collection.<br/>
                        • Repaired components carry a 90-Day Reign Care Warranty.<br/>
                        • Free diagnostics available for all Reign VIP members.<br/>
                        <br/>
                        <i>Reign Care Lab • Quality Diagnostics You Can Trust</i>
                    </div>
                </div>
            </body>
            </html>
        """.format(ticket.estimatedCost.toInt())
    }

    private fun escapeHtml(input: String): String {
        return input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
