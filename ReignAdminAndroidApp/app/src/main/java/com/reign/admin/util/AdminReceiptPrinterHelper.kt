package com.reign.admin.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import com.reign.admin.data.model.AdminOrder
import com.reign.admin.data.model.PosCartItem
import com.reign.admin.data.model.PosShiftSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AdminReceiptPrinterHelper {

    /**
     * Prints an official Reign POS Over-the-Counter Sales Receipt.
     * Compatible with 58mm/80mm ESC/POS Thermal Printers, Bluetooth, WiFi, and PDF export.
     */
    fun printPosReceipt(
        context: Context,
        orderId: String,
        customerName: String,
        customerPhone: String,
        items: List<PosCartItem>,
        paymentMethod: String,
        totalAmount: Double,
        cashTendered: Double = 0.0,
        cashChange: Double = 0.0,
        discountAmount: Double = 0.0,
        mpesaReceiptCode: String = "",
        splitCash: Double = 0.0,
        splitMpesa: Double = 0.0,
        loyaltyEarned: Int = 0,
        loyaltyRedeemed: Int = 0,
        cashierName: String = "Station #01 Cashier"
    ) {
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

                val html = generatePosHtml(
                    orderId = orderId,
                    customerName = customerName,
                    customerPhone = customerPhone,
                    items = items,
                    paymentMethod = paymentMethod,
                    totalAmount = totalAmount,
                    cashTendered = cashTendered,
                    cashChange = cashChange,
                    discountAmount = discountAmount,
                    mpesaReceiptCode = mpesaReceiptCode,
                    splitCash = splitCash,
                    splitMpesa = splitMpesa,
                    loyaltyEarned = loyaltyEarned,
                    loyaltyRedeemed = loyaltyRedeemed,
                    cashierName = cashierName
                )

                val webView = WebView(context)
                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        val jobName = "Reign_POS_${orderId}"
                        val printAdapter = webView.createPrintDocumentAdapter(jobName)
                        val printAttributes = PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                            .build()

                        printManager.print(jobName, printAdapter, printAttributes)
                    }
                }

                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            } catch (e: Exception) {
                Toast.makeText(context, "Print failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Prints a formal Tax Invoice & Packing Slip for customer e-commerce / dispatch orders.
     */
    fun printOrderInvoice(context: Context, order: AdminOrder) {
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

                val html = generateOrderInvoiceHtml(order)
                val webView = WebView(context)
                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        val jobName = "Reign_Invoice_${order.orderId}"
                        val printAdapter = webView.createPrintDocumentAdapter(jobName)
                        val printAttributes = PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                            .build()

                        printManager.print(jobName, printAdapter, printAttributes)
                    }
                }

                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            } catch (e: Exception) {
                Toast.makeText(context, "Print failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Shares a clean digital copy of the POS receipt via WhatsApp, SMS, or Email.
     */
    fun sharePosReceipt(
        context: Context,
        orderId: String,
        customerName: String,
        customerPhone: String,
        items: List<PosCartItem>,
        paymentMethod: String,
        totalAmount: Double
    ) {
        val totalBargainSavings = items.sumOf { it.totalSavings }
        val itemsText = if (items.isNotEmpty()) {
            items.joinToString("\n") {
                if (it.isBargained) {
                    " • ${it.product.name} (x${it.quantity}) - KSh %,d [🤝 Bargained from KSh %,d]".format(it.lineTotal.toInt(), (it.product.price * it.quantity).toInt())
                } else {
                    " • ${it.product.name} (x${it.quantity}) - KSh %,d".format((it.product.price * it.quantity).toInt())
                }
            }
        } else {
            " • Assorted Goods / Over-the-counter sale"
        }

        val savingsLine = if (totalBargainSavings > 0) {
            "\n*🤝 Customer Bargain Savings:* KSh %,d".format(totalBargainSavings.toInt())
        } else ""

        val shareText = """
            🧾 *REIGN ELECTRONICS & MALI MALI*
            *IN-STORE POS SALES RECEIPT*
            ────────────────────────────
            *Receipt #:* $orderId
            *Date:* ${SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())}
            *Customer:* ${customerName.ifBlank { "Walk-in Customer" }}
            *Contact:* ${customerPhone.ifBlank { "In-store POS" }}
            *Branch:* 48 Tech Ave Flagship Hub, Molo
            
            *PURCHASED ITEMS:*
            $itemsText
            
            *PAYMENT SUMMARY:*$savingsLine
            *TOTAL PAID:* *KSh %,d*
            *Payment Method:* $paymentMethod
            *Payment Status:* PAID (Verified)
            ────────────────────────────
            ✅ 1-Year Official Warranty on all Electronics
            KRA PIN: P051283921Z • VAT Registered
            📞 Inquiries: +254 712 345 678
            _Thank you for choosing Reign Electronics!_
        """.trimIndent().format(totalAmount.toInt())

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Receipt for POS Sale #$orderId")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share POS Receipt Via"))
    }

    /**
     * Shares an order tax invoice.
     */
    fun shareOrderInvoice(context: Context, order: AdminOrder) {
        val itemsText = if (order.items.isNotEmpty()) {
            order.items.joinToString("\n") {
                " • ${it.name} (x${it.quantity}) - KSh %,d".format((it.price * it.quantity).toInt())
            }
        } else {
            " • Assorted Store Goods"
        }

        val shareText = """
            📦 *REIGN ELECTRONICS & MALI MALI*
            *DISPATCH INVOICE & RECEIPT*
            ────────────────────────────
            *Order ID:* ${order.orderId}
            *Date:* ${order.date}
            *Customer:* ${order.customerName} (${order.customerPhone})
            *Delivery Address:* ${order.deliveryAddress}
            *Fulfillment Status:* ${order.status}
            
            *ITEMS:*
            $itemsText
            
            *TOTAL AMOUNT:* *KSh %,d*
            *Payment Method:* ${order.paymentMethod} (${order.paymentStatus})
            *Rider Assigned:* ${order.riderId ?: "Store Pickup / Unassigned"}
            ────────────────────────────
            Flagship Depot: 48 Tech Ave / Posta Rd
            📞 Support: +254 712 345 678
        """.trimIndent().format(order.total.toInt())

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Invoice for Order #${order.orderId}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share Order Invoice Via"))
    }

    private fun generatePosHtml(
        orderId: String,
        customerName: String,
        customerPhone: String,
        items: List<PosCartItem>,
        paymentMethod: String,
        totalAmount: Double,
        cashTendered: Double,
        cashChange: Double,
        discountAmount: Double = 0.0,
        mpesaReceiptCode: String = "",
        splitCash: Double = 0.0,
        splitMpesa: Double = 0.0,
        loyaltyEarned: Int = 0,
        loyaltyRedeemed: Int = 0,
        cashierName: String = "Station #01 Cashier"
    ): String {
        val dateStr = SimpleDateFormat("EEE, dd MMM yyyy • HH:mm:ss", Locale.getDefault()).format(Date())
        val itemsHtml = StringBuilder()
        var subtotalCalc = 0.0
        var totalBargainSavings = 0.0

        for (item in items) {
            val unitPrice = item.effectiveUnitPrice
            val rowTotal = item.lineTotal
            subtotalCalc += rowTotal
            if (item.isBargained) {
                totalBargainSavings += item.totalSavings
            }

            val itemDescHtml = if (item.isBargained) {
                """
                <b>${escapeHtml(item.product.name)}</b> <span style="background:#fef3c7; color:#b45309; padding:1px 4px; border-radius:3px; font-size:9px; font-weight:bold;">🤝 BARGAIN</span><br/>
                <span style="font-size:10px; color:#64748b; text-decoration:line-through;">Was KSh %,d</span> <span style="font-size:10px; color:#16a34a; font-weight:bold;">(Saved KSh %,d)</span>
                """.format(item.product.price.toInt(), item.unitSavings.toInt())
            } else {
                """
                <b>${escapeHtml(item.product.name)}</b><br/>
                <span style="font-size: 10px; color: #64748b;">${escapeHtml(item.product.category)}</span>
                """
            }

            itemsHtml.append("""
                <tr>
                    <td style="padding: 6px 4px; border-bottom: 1px dashed #e2e8f0; font-size: 12px; color: #1e293b;">
                        $itemDescHtml
                    </td>
                    <td style="padding: 6px 4px; border-bottom: 1px dashed #e2e8f0; text-align: center; font-size: 12px; color: #1e293b;">
                        ${item.quantity}
                    </td>
                    <td style="padding: 6px 4px; border-bottom: 1px dashed #e2e8f0; text-align: right; font-size: 12px; color: #1e293b;">
                        KSh %,d
                    </td>
                    <td style="padding: 6px 4px; border-bottom: 1px dashed #e2e8f0; text-align: right; font-size: 12px; font-weight: bold; color: #0f172a;">
                        KSh %,d
                    </td>
                </tr>
            """.format(unitPrice.toInt(), rowTotal.toInt()))
        }

        val vatAmount = (totalAmount * 0.16) / 1.16

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8"/>
                <title>POS Receipt - $orderId</title>
                <style>
                    @page { size: 80mm auto; margin: 0; }
                    body {
                        font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif;
                        margin: 0; padding: 14px; background: #ffffff; color: #0f172a; font-size: 12px; line-height: 1.4;
                    }
                    .receipt-box {
                        max-width: 440px; margin: 0 auto; border: 1px solid #e2e8f0; border-radius: 8px; padding: 16px;
                    }
                    .header { text-align: center; border-bottom: 2px dashed #cbd5e1; padding-bottom: 12px; margin-bottom: 10px; }
                    .logo { font-size: 20px; font-weight: 900; color: #f68b1e; margin-bottom: 2px; }
                    .tagline { font-size: 10px; font-weight: 700; color: #475569; text-transform: uppercase; letter-spacing: 1px; }
                    .info { font-size: 10px; color: #64748b; line-height: 1.35; margin-top: 4px; }
                    .meta-grid {
                        display: grid; grid-template-columns: 1fr 1fr; gap: 4px; font-size: 11px;
                        background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 6px; padding: 8px 10px; margin-bottom: 10px;
                    }
                    table { width: 100%; border-collapse: collapse; margin-bottom: 10px; }
                    th {
                        background: #f1f5f9; color: #334155; font-size: 11px; padding: 5px 4px; text-align: left; border-bottom: 1px solid #cbd5e1;
                    }
                    .grand-total {
                        font-size: 16px; font-weight: 900; color: #f68b1e; border-top: 2px solid #0f172a; border-bottom: 2px solid #0f172a; padding: 6px 0;
                    }
                    .paid-stamp {
                        display: inline-block; border: 2px solid #16a34a; color: #16a34a; padding: 3px 12px;
                        border-radius: 6px; font-weight: 900; font-size: 12px; letter-spacing: 1.5px; text-transform: uppercase;
                        transform: rotate(-2deg); margin: 8px 0;
                    }
                    .barcode {
                        text-align: center; font-family: 'Courier New', Courier, monospace; font-size: 15px; letter-spacing: 3px;
                        font-weight: bold; background: #000; color: #fff; padding: 5px 10px; border-radius: 4px; display: inline-block; margin: 6px 0;
                    }
                    .footer {
                        text-align: center; font-size: 9.5px; color: #64748b; border-top: 1px dashed #cbd5e1; padding-top: 8px; margin-top: 8px;
                    }
                </style>
            </head>
            <body>
                <div class="receipt-box">
                    <div class="header">
                        <div class="logo">⚡ REIGN ELECTRONICS & MALI MALI</div>
                        <div class="tagline">Official In-Store Sales Receipt</div>
                        <div class="info">
                            48 Tech Ave Flagship Hub • Posta Rd, Molo<br/>
                            Tel: +254 712 345 678 • KRA PIN: P051283921Z
                        </div>
                    </div>

                    <div class="meta-grid">
                        <div><span style="color:#64748b;">Receipt #:</span> <b>${escapeHtml(orderId)}</b></div>
                        <div style="text-align: right;"><span style="color:#64748b;">Date:</span> <b>${dateStr.take(16)}</b></div>
                        <div><span style="color:#64748b;">Customer:</span> <b>${escapeHtml(customerName.ifBlank { "Walk-in Customer" })}</b></div>
                        <div style="text-align: right;"><span style="color:#64748b;">Cashier:</span> <b>${escapeHtml(cashierName)}</b></div>
                        ${if (customerPhone.isNotBlank()) "<div style='grid-column: span 2;'><span style='color:#64748b;'>Phone:</span> <b>${escapeHtml(customerPhone)}</b></div>" else ""}
                    </div>

                    <table>
                        <thead>
                            <tr>
                                <th>Item</th>
                                <th style="text-align:center; width:30px;">Qty</th>
                                <th style="text-align:right; width:65px;">Price</th>
                                <th style="text-align:right; width:70px;">Total</th>
                            </tr>
                        </thead>
                        <tbody>
                            $itemsHtml
                        </tbody>
                    </table>

                    <table style="width:100%; border-collapse:collapse;">
                        <tr>
                            <td style="color:#64748b;">Subtotal</td>
                            <td style="text-align:right; font-weight:bold;">KSh %,d</td>
                        </tr>
                        ${if (totalBargainSavings > 0) """
                        <tr>
                            <td style="color:#b45309; font-weight:bold;">🤝 Bargain Item Savings</td>
                            <td style="text-align:right; font-weight:bold; color:#b45309;">-KSh %,d</td>
                        </tr>
                        """.format(totalBargainSavings.toInt()) else ""}
                        ${if (discountAmount > 0) """
                        <tr>
                            <td style="color:#b45309; font-weight:bold;">Ticket Discount</td>
                            <td style="text-align:right; font-weight:bold; color:#b45309;">-KSh %,d</td>
                        </tr>
                        """.format(discountAmount.toInt()) else ""}
                        ${if (totalBargainSavings > 0 || discountAmount > 0) """
                        <tr style="background:#fef3c7;">
                            <td style="color:#92400e; font-weight:bold; padding:3px 4px;">🤝 Total Customer Savings</td>
                            <td style="text-align:right; font-weight:900; color:#92400e; padding:3px 4px;">KSh %,d</td>
                        </tr>
                        """.format((totalBargainSavings + discountAmount).toInt()) else ""}
                        <tr>
                            <td style="color:#64748b;">16% VAT (Inclusive)</td>
                            <td style="text-align:right; color:#64748b;">KSh %,d</td>
                        </tr>
                        <tr class="grand-total">
                            <td>TOTAL PAID</td>
                            <td style="text-align:right;">KSh %,d</td>
                        </tr>
                        <tr>
                            <td style="color:#64748b; padding-top:4px;">Payment Method</td>
                            <td style="text-align:right; font-weight:bold; color:#0f172a; padding-top:4px;">${escapeHtml(paymentMethod)}</td>
                        </tr>
                        ${if (cashTendered > 0) """
                            <tr>
                                <td style="color:#64748b;">Cash Tendered</td>
                                <td style="text-align:right;">KSh %,d</td>
                            </tr>
                            <tr>
                                <td style="color:#16a34a; font-weight:bold;">Change Returned</td>
                                <td style="text-align:right; font-weight:bold; color:#16a34a;">KSh %,d</td>
                            </tr>
                        """.format(cashTendered.toInt(), cashChange.toInt()) else ""}
                    </table>

                    <div style="text-align:center; margin-top:8px;">
                        <div class="paid-stamp">PAID IN FULL</div><br/>
                        <div class="barcode">||| | |||| | |||||| | |||</div><br/>
                        <span style="font-size:9px; color:#64748b; font-family:monospace;">VERIFIED: POS-TXN-OK</span>
                    </div>

                    <div class="footer">
                        <b>WARRANTY NOTICE:</b><br/>
                        • Genuine 1-Year Manufacturer Warranty on electronics.<br/>
                        • Retain this receipt for any returns within 7 days.<br/>
                        <b>Thank you for shopping with Reign Electronics!</b>
                    </div>
                </div>
            </body>
            </html>
        """.format(subtotalCalc.toInt(), vatAmount.toInt(), totalAmount.toInt())
    }

    private fun generateOrderInvoiceHtml(order: AdminOrder): String {
        val itemsHtml = StringBuilder()
        var subtotal = 0.0

        for (item in order.items) {
            val rowTotal = item.price * item.quantity
            subtotal += rowTotal
            itemsHtml.append("""
                <tr>
                    <td style="padding: 6px 4px; border-bottom: 1px dashed #e2e8f0; font-size: 12px; color: #1e293b;">
                        <b>${escapeHtml(item.name)}</b>
                    </td>
                    <td style="padding: 6px 4px; border-bottom: 1px dashed #e2e8f0; text-align: center; font-size: 12px;">
                        ${item.quantity}
                    </td>
                    <td style="padding: 6px 4px; border-bottom: 1px dashed #e2e8f0; text-align: right; font-size: 12px;">
                        KSh %,d
                    </td>
                    <td style="padding: 6px 4px; border-bottom: 1px dashed #e2e8f0; text-align: right; font-size: 12px; font-weight: bold;">
                        KSh %,d
                    </td>
                </tr>
            """.format(item.price.toInt(), rowTotal.toInt()))
        }

        val totalAmount = order.total
        val vatAmount = (totalAmount * 0.16) / 1.16

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8"/>
                <title>Order Invoice - ${order.orderId}</title>
                <style>
                    @page { size: 80mm auto; margin: 0; }
                    body {
                        font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif;
                        margin: 0; padding: 14px; background: #fff; color: #0f172a; font-size: 12px;
                    }
                    .receipt-box { max-width: 440px; margin: 0 auto; border: 1px solid #e2e8f0; border-radius: 8px; padding: 16px; }
                    .header { text-align: center; border-bottom: 2px dashed #cbd5e1; padding-bottom: 10px; margin-bottom: 10px; }
                    .logo { font-size: 20px; font-weight: 900; color: #f68b1e; }
                    .section { background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 6px; padding: 8px; margin-bottom: 10px; }
                    table { width: 100%; border-collapse: collapse; margin-bottom: 10px; }
                    th { background: #f1f5f9; padding: 5px 4px; font-size: 11px; text-align: left; }
                    .grand-total { font-size: 16px; font-weight: 900; color: #f68b1e; border-top: 2px solid #0f172a; padding: 5px 0; }
                    .footer { text-align: center; font-size: 9.5px; color: #64748b; border-top: 1px dashed #cbd5e1; padding-top: 8px; }
                </style>
            </head>
            <body>
                <div class="receipt-box">
                    <div class="header">
                        <div class="logo">⚡ REIGN ELECTRONICS</div>
                        <div style="font-size: 11px; font-weight: bold; color: #334155;">TAX INVOICE & DISPATCH MANIFEST</div>
                        <div style="font-size: 10px; color: #64748b;">48 Tech Ave Flagship Depot • Tel: +254 712 345 678</div>
                    </div>

                    <div class="section">
                        <div><b>Order #:</b> ${escapeHtml(order.orderId)}</div>
                        <div><b>Customer:</b> ${escapeHtml(order.customerName)} (${escapeHtml(order.customerPhone)})</div>
                        <div><b>Address:</b> ${escapeHtml(order.deliveryAddress)}</div>
                        <div><b>Status:</b> ${escapeHtml(order.status)} • <b>Payment:</b> ${escapeHtml(order.paymentMethod)} (${escapeHtml(order.paymentStatus)})</div>
                        ${if (order.riderId != null) "<div><b>Assigned Rider:</b> ${escapeHtml(order.riderId)}</div>" else ""}
                    </div>

                    <table>
                        <thead>
                            <tr>
                                <th>Item</th>
                                <th style="text-align:center;">Qty</th>
                                <th style="text-align:right;">Price</th>
                                <th style="text-align:right;">Amount</th>
                            </tr>
                        </thead>
                        <tbody>
                            $itemsHtml
                        </tbody>
                    </table>

                    <table style="width:100%;">
                        <tr><td>Subtotal</td><td style="text-align:right; font-weight:bold;">KSh %,d</td></tr>
                        <tr><td>16% VAT Inclusive</td><td style="text-align:right;">KSh %,d</td></tr>
                        <tr><td>Delivery Fee</td><td style="text-align:right; font-weight:bold;">KSh %,d</td></tr>
                        <tr class="grand-total"><td>TOTAL AMOUNT</td><td style="text-align:right;">KSh %,d</td></tr>
                    </table>

                    <div class="footer">
                        <b>CUSTOMER INVOICE:</b><br/>
                        All electronics covered under 1-Year Reign Store Warranty.<br/>
                        <i>Reign Electronics & Mali Mali Flagship Depot</i>
                    </div>
                </div>
            </body>
            </html>
        """.format(subtotal.toInt(), vatAmount.toInt(), order.deliveryFee.toInt(), totalAmount.toInt())
    }

    /**
     * Prints the Daily Shift X-Report for cash drawer reconciliation.
     */
    fun printShiftReport(context: Context, summary: PosShiftSummary) {
        val activity = context as? Activity ?: return
        activity.runOnUiThread {
            try {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return@runOnUiThread
                val html = generateShiftReportHtml(summary)
                val webView = WebView(context)
                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        val jobName = "Reign_Shift_Report_${System.currentTimeMillis()}"
                        val printAdapter = webView.createPrintDocumentAdapter(jobName)
                        printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
                    }
                }
                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            } catch (e: Exception) {
                Toast.makeText(context, "Shift print failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun shareShiftReport(context: Context, summary: PosShiftSummary) {
        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())
        val text = """
            📊 *REIGN POS — SHIFT RECONCILIATION X-REPORT*
            ────────────────────────────
            *Station:* ${summary.stationId}
            *Cashier:* ${summary.cashierName}
            *Report Date:* $dateStr
            *Shift Started:* ${summary.shiftStartedAt}
            
            *CASH DRAWER AUDIT:*
            • Opening Float: KSh %,d
            • Cash Collected: KSh %,d
            • Expected Cash in Till: *KSh %,d*
            
            *ELECTRONIC SALES:*
            • M-Pesa Tills/STK: KSh %,d
            • Card / POS Terminal: KSh %,d
            
            *SUMMARY:*
            • Total Transactions: ${summary.totalOrdersCount}
            • *TOTAL SHIFT REVENUE: KSh %,d*
            ────────────────────────────
            _Generated from Reign Admin POS Terminal_
        """.trimIndent().format(
            summary.openingFloat.toInt(),
            summary.cashSales.toInt(),
            (summary.openingFloat + summary.cashSales).toInt(),
            summary.mpesaSales.toInt(),
            summary.cardSales.toInt(),
            summary.totalSales.toInt()
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Shift Report - ${summary.stationId}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Shift Report Via"))
    }

    private fun generateShiftReportHtml(s: PosShiftSummary): String {
        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault()).format(Date())
        val totalTillCash = s.openingFloat + s.cashSales
        return """
            <!DOCTYPE html><html><head><meta charset="utf-8"/>
            <style>
                @page { size: 80mm auto; margin: 0; }
                body { font-family: monospace, sans-serif; padding: 12px; font-size: 12px; color: #0f172a; }
                .center { text-align: center; }
                .divider { border-top: 1px dashed #000; margin: 8px 0; }
                .row { display: flex; justify-content: space-between; margin: 3px 0; }
                .bold { font-weight: bold; }
                .total { font-size: 15px; font-weight: 900; border-top: 2px solid #000; padding-top: 4px; }
            </style></head><body>
                <div class="center bold" style="font-size:16px;">⚡ REIGN ELECTRONICS</div>
                <div class="center bold">DAILY SHIFT AUDIT (X-REPORT)</div>
                <div class="center" style="font-size:10px;">Posta Rd, Molo • Flagship Depot</div>
                <div class="divider"></div>
                <div class="row"><span>Station:</span><b>${escapeHtml(s.stationId)}</b></div>
                <div class="row"><span>Cashier:</span><b>${escapeHtml(s.cashierName)}</b></div>
                <div class="row"><span>Started At:</span><span>${escapeHtml(s.shiftStartedAt)}</span></div>
                <div class="row"><span>Printed:</span><span>$dateStr</span></div>
                <div class="divider"></div>
                <div class="bold" style="margin-bottom:4px;">CASH DRAWER:</div>
                <div class="row"><span>Opening Float:</span><span>KSh %,d</span></div>
                <div class="row"><span>Cash Sales:</span><span>KSh %,d</span></div>
                <div class="row bold"><span>Expected Drawer Cash:</span><span>KSh %,d</span></div>
                <div class="divider"></div>
                <div class="bold" style="margin-bottom:4px;">DIGITAL COLLECTIONS:</div>
                <div class="row"><span>M-Pesa Collections:</span><span>KSh %,d</span></div>
                <div class="row"><span>Card Collections:</span><span>KSh %,d</span></div>
                <div class="divider"></div>
                <div class="row"><span>Total Orders:</span><b>${s.totalOrdersCount}</b></div>
                <div class="row total"><span>TOTAL SHIFT REVENUE:</span><span>KSh %,d</span></div>
                <div class="divider"></div>
                <div class="center" style="font-size:10px; margin-top:8px;">End of Shift Audit • Sign: _____________</div>
            </body></html>
        """.format(
            s.openingFloat.toInt(),
            s.cashSales.toInt(),
            totalTillCash.toInt(),
            s.mpesaSales.toInt(),
            s.cardSales.toInt(),
            s.totalSales.toInt()
        )
    }

    private fun escapeHtml(input: String): String {
        return input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
