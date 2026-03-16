package com.splitapp.service;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import com.splitapp.model.*;

import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class PdfExportService {

    private static final Font TITLE_FONT    = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD, BaseColor.WHITE);
    private static final Font HEADING_FONT  = new Font(Font.FontFamily.HELVETICA, 13, Font.BOLD, new BaseColor(52, 152, 219));
    private static final Font NORMAL_FONT   = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL, BaseColor.DARK_GRAY);
    private static final Font BOLD_FONT     = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.BLACK);
    private static final Font GREEN_FONT    = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, new BaseColor(39, 174, 96));
    private static final Font RED_FONT      = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, new BaseColor(192, 57, 43));
    private static final BaseColor HEADER_BG = new BaseColor(52, 73, 94);
    private static final BaseColor ROW_ALT   = new BaseColor(245, 245, 245);

    public void export(String filePath, Group group, List<Expense> expenses,
                       List<User> members, Map<Integer, BigDecimal> balances,
                       List<DebtEntry> debts, LocalDate from, LocalDate to) throws Exception {

        Document doc = new Document(PageSize.A4, 40, 40, 50, 40);
        PdfWriter.getInstance(doc, new FileOutputStream(filePath));
        doc.open();

        // ---- Header Banner ----
        PdfPTable banner = new PdfPTable(1);
        banner.setWidthPercentage(100);
        PdfPCell bannerCell = new PdfPCell(new Phrase("SplitApp – " + group.getName(), TITLE_FONT));
        bannerCell.setBackgroundColor(HEADER_BG);
        bannerCell.setPadding(14);
        bannerCell.setBorder(Rectangle.NO_BORDER);
        banner.addCell(bannerCell);
        doc.add(banner);
        doc.add(Chunk.NEWLINE);

        // ---- Report info ----
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        doc.add(new Paragraph("Period: " + (from != null ? from.format(fmt) : "All") +
                " – " + (to != null ? to.format(fmt) : "All"), NORMAL_FONT));
        if (group.getDescription() != null && !group.getDescription().isBlank()) {
            doc.add(new Paragraph("Description: " + group.getDescription(), NORMAL_FONT));
        }
        doc.add(Chunk.NEWLINE);

        // ---- Member Balances ----
        doc.add(new Paragraph("Member Balances", HEADING_FONT));
        doc.add(Chunk.NEWLINE);

        PdfPTable balTable = new PdfPTable(new float[]{3, 2, 2});
        balTable.setWidthPercentage(100);
        addHeaderRow(balTable, "Member", "Status", "Balance (MDL)");

        for (User u : members) {
            BigDecimal bal = balances.getOrDefault(u.getId(), BigDecimal.ZERO);
            String status  = bal.compareTo(BigDecimal.ZERO) > 0 ? "To receive"
                    : bal.compareTo(BigDecimal.ZERO) < 0 ? "Owes" : "Settled";
            Font f = bal.compareTo(BigDecimal.ZERO) > 0 ? GREEN_FONT
                    : bal.compareTo(BigDecimal.ZERO) < 0 ? RED_FONT : NORMAL_FONT;
            addBalanceRow(balTable, u.getDisplayName(), status, String.format("%.2f", bal.abs()), f);
        }
        doc.add(balTable);
        doc.add(Chunk.NEWLINE);

        // ---- Simplified Payments ----
        doc.add(new Paragraph("Simplified Payments", HEADING_FONT));
        doc.add(Chunk.NEWLINE);
        if (debts.isEmpty()) {
            doc.add(new Paragraph("Everyone is settled!", GREEN_FONT));
        } else {
            PdfPTable debtTable = new PdfPTable(new float[]{3, 1, 3, 2});
            debtTable.setWidthPercentage(100);
            addHeaderRow(debtTable, "From", "→", "To", "Amount (MDL)");
            for (DebtEntry d : debts) {
                addDebtRow(debtTable, d.getFromName(), "→", d.getToName(),
                        String.format("%.2f", d.getAmount()));
            }
            doc.add(debtTable);
        }
        doc.add(Chunk.NEWLINE);

        // ---- Expense List ----
        doc.add(new Paragraph("Expense History", HEADING_FONT));
        doc.add(Chunk.NEWLINE);

        PdfPTable expTable = new PdfPTable(new float[]{2, 4, 2, 2, 2});
        expTable.setWidthPercentage(100);
        addHeaderRow(expTable, "Date", "Description", "Category", "Paid By", "Amount (MDL)");

        boolean alt = false;
        for (Expense e : expenses) {
            BaseColor bg = alt ? ROW_ALT : BaseColor.WHITE;
            addColoredRow(expTable, bg,
                    e.getExpenseDate().format(fmt),
                    e.getDescription(),
                    e.getCategory().name(),
                    e.getPaidByName() != null ? e.getPaidByName() : "—",
                    String.format("%.2f", e.getAmount())
            );
            alt = !alt;
        }
        doc.add(expTable);

        // ---- Total ----
        doc.add(Chunk.NEWLINE);
        BigDecimal total = expenses.stream().map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Paragraph totalPara = new Paragraph("Total expenses: " + String.format("%.2f MDL", total), BOLD_FONT);
        totalPara.setAlignment(Element.ALIGN_RIGHT);
        doc.add(totalPara);

        doc.close();
    }

    private void addHeaderRow(PdfPTable t, String... headers) {
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.WHITE)));
            cell.setBackgroundColor(HEADER_BG);
            cell.setPadding(6);
            t.addCell(cell);
        }
    }

    private void addBalanceRow(PdfPTable t, String v1, String v2, String v3, Font lastFont) {
        PdfPCell c1 = new PdfPCell(new Phrase(v1, NORMAL_FONT)); c1.setPadding(5); t.addCell(c1);
        PdfPCell c2 = new PdfPCell(new Phrase(v2, NORMAL_FONT)); c2.setPadding(5); t.addCell(c2);
        PdfPCell c3 = new PdfPCell(new Phrase(v3, lastFont));    c3.setPadding(5); t.addCell(c3);
    }

    private void addDebtRow(PdfPTable t, String v1, String v2, String v3, String v4) {
        PdfPCell c1 = new PdfPCell(new Phrase(v1, RED_FONT));    c1.setPadding(5); t.addCell(c1);
        PdfPCell c2 = new PdfPCell(new Phrase(v2, NORMAL_FONT)); c2.setPadding(5); t.addCell(c2);
        PdfPCell c3 = new PdfPCell(new Phrase(v3, GREEN_FONT));  c3.setPadding(5); t.addCell(c3);
        PdfPCell c4 = new PdfPCell(new Phrase(v4, BOLD_FONT));   c4.setPadding(5); t.addCell(c4);
    }

    private void addColoredRow(PdfPTable t, BaseColor bg, String... values) {
        for (String v : values) {
            PdfPCell cell = new PdfPCell(new Phrase(v, NORMAL_FONT));
            cell.setPadding(5);
            cell.setBackgroundColor(bg);
            t.addCell(cell);
        }
    }
}