package com.bank.actions;

import com.bank.dao.Account;
import com.bank.dao.AccountDAO;
import com.bank.dao.Transaction;
import com.bank.dao.TransactionDAO;
import com.bank.dao.User;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import org.apache.struts.action.Action;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.Date;
import java.util.List;

/**
 * Streams the account statement as a PDF attachment (Issue #8).
 * No Struts forward — writes directly to the response output stream.
 */
public class StatementPdfAction extends Action {

    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
                                 HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        HttpSession session = request.getSession(false);
        User user = (User) (session != null ? session.getAttribute("user") : null);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return null;
        }

        String accountIdStr = request.getParameter("accountId");
        if (accountIdStr == null || accountIdStr.trim().isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "accountId is required.");
            return null;
        }

        int accountId = Integer.parseInt(accountIdStr.trim());
        AccountDAO accountDAO = new AccountDAO();
        TransactionDAO transactionDAO = new TransactionDAO();

        Account account = accountDAO.findById(accountId);
        if (account == null || account.getUserId() != user.getId()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied.");
            return null;
        }

        List<Transaction> transactions = transactionDAO.findByAccountId(accountId);

        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"statement_" + account.getAccountNumber() + ".pdf\"");
        response.setHeader("Cache-Control", "no-cache, no-store");

        Document doc = new Document();
        PdfWriter.getInstance(doc, response.getOutputStream());
        doc.open();

        // Header
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
        Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10);

        Paragraph title = new Paragraph("ABC Bank — Account Statement", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        doc.add(title);
        doc.add(Chunk.NEWLINE);

        doc.add(new Paragraph("Account: " + account.getAccountNumber(), normalFont));
        doc.add(new Paragraph("Account Holder: " + user.getUsername(), normalFont));
        doc.add(new Paragraph("Current Balance: " + account.getBalance(), normalFont));
        doc.add(new Paragraph("Generated: " + new Date(), normalFont));
        doc.add(Chunk.NEWLINE);

        // Transaction table
        PdfPTable table = new PdfPTable(5);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{18f, 16f, 16f, 12f, 38f});

        String[] headers = {"Date", "From", "To", "Amount", "Description"};
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
            cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(4);
            table.addCell(cell);
        }

        if (transactions.isEmpty()) {
            PdfPCell noData = new PdfPCell(new Phrase("No transactions found.", normalFont));
            noData.setColspan(5);
            noData.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(noData);
        } else {
            for (Transaction tx : transactions) {
                String amtDisplay = tx.getAmount().toString();
                if (tx.getFromAccountId() == accountId) amtDisplay = "-" + amtDisplay;

                table.addCell(new Phrase(tx.getTimestamp() != null ? tx.getTimestamp().toString() : "", normalFont));
                table.addCell(new Phrase(tx.getFromAccountNumber() != null ? tx.getFromAccountNumber() : "", normalFont));
                table.addCell(new Phrase(tx.getToAccountNumber() != null ? tx.getToAccountNumber() : "", normalFont));
                table.addCell(new Phrase(amtDisplay, normalFont));
                table.addCell(new Phrase(tx.getDescription() != null ? tx.getDescription() : "", normalFont));
            }
        }

        doc.add(table);
        doc.close();
        return null;
    }
}
