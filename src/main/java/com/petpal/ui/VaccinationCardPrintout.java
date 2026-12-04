package com.petpal.ui;

import com.petpal.model.VaccinationCard;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.text.AttributedString;

/** Renders an issued card with repeated headings on every printed page. */
final class VaccinationCardPrintout implements Printable {
    private static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
    private static final Font LABEL = BODY.deriveFont(Font.BOLD);
    private static final Font TITLE = LABEL.deriveFont(18f);
    private static final int ROW_HEIGHT = 20;
    private static final int INSET = 12;
    private final VaccinationCard card;

    VaccinationCardPrintout(VaccinationCard card) {
        this.card = card;
    }

    @Override
    public int print(Graphics graphics, PageFormat page, int index) throws PrinterException {
        if (page.getImageableWidth() < 300) {
            throw new PrinterException("Select paper with a printable width of at least 300 points.");
        }
        Graphics2D paper = (Graphics2D) graphics.create();
        try {
            paper.translate(page.getImageableX(), page.getImageableY());
            paper.setColor(Color.BLACK);
            int width = (int) page.getImageableWidth() - 2 * INSET;
            float y = drawHeader(paper, width);
            int rowsPerPage = (int) ((page.getImageableHeight() - y - ROW_HEIGHT - 28) / ROW_HEIGHT);
            if (rowsPerPage < 1) {
                throw new PrinterException("Select a larger paper size for this vaccination card.");
            }
            int totalRows = Math.max(1, card.doses().size());
            long start = (long) index * rowsPerPage;
            if (index < 0 || start >= totalRows) {
                return NO_SUCH_PAGE;
            }
            int end = (int) Math.min(start + rowsPerPage, totalRows);
            y = drawRow(paper, y, width, LABEL, "Dose", "Date given", "Next visit at this dose", "Status");
            for (int row = (int) start; row < end; row++) {
                if (card.doses().isEmpty()) {
                    y = drawRow(paper, y, width, BODY, "-", "-", "-", "No doses");
                } else {
                    VaccinationCard.Dose dose = card.doses().get(row);
                    y = drawRow(paper, y, width, BODY, Integer.toString(dose.number()),
                            date(dose.given()), date(dose.nextAppointment()), dose.status());
                }
            }
            long pageCount = (totalRows + (long) rowsPerPage - 1) / rowsPerPage;
            paper.setFont(BODY);
            paper.drawString("Page " + (index + 1) + " of " + pageCount, INSET, y + 16);
            return PAGE_EXISTS;
        } finally {
            paper.dispose();
        }
    }

    private float drawHeader(Graphics2D paper, int width) {
        paper.setFont(TITLE);
        paper.drawString("PetPal Vaccination Card", INSET, 30);
        float y = line(paper, "Card #" + card.id() + "    " + card.status(), width, 40, LABEL);
        y = line(paper, "Pet: " + card.pet(), width, y + 4, BODY);
        y = line(paper, "Client: " + card.client(), width, y + 4, BODY);
        y = line(paper, "Vaccine: " + card.vaccine(), width, y + 4, BODY);
        y = line(paper, "Required doses: " + card.requiredDoses(), width, y + 4, BODY);
        return line(paper, "Next appointment: " + date(card.nextAppointment()), width, y + 4, LABEL) + 12;
    }

    private float line(Graphics2D paper, String text, int width, float y, Font font) {
        AttributedString paragraph = new AttributedString(text.replaceAll("[\\p{Cntrl}]", " "));
        paragraph.addAttribute(TextAttribute.FONT, font);
        var iterator = paragraph.getIterator();
        LineBreakMeasurer measurer = new LineBreakMeasurer(iterator, paper.getFontRenderContext());
        while (measurer.getPosition() < iterator.getEndIndex()) {
            TextLayout layout = measurer.nextLayout(width);
            y += layout.getAscent();
            layout.draw(paper, INSET, y);
            y += layout.getDescent() + layout.getLeading();
        }
        return y;
    }

    private float drawRow(Graphics2D paper, float y, int width, Font font,
                          String number, String given, String next, String status) {
        paper.setFont(font);
        paper.drawLine(INSET, (int) y, INSET + width, (int) y);
        paper.drawString(number, INSET + 4, y + 14);
        paper.drawString(given, INSET + width * 0.14f, y + 14);
        paper.drawString(next, INSET + width * 0.38f, y + 14);
        paper.drawString(status, INSET + width * 0.83f, y + 14);
        return y + ROW_HEIGHT;
    }

    private String date(java.time.LocalDate value) {
        return value == null ? "-" : value.toString();
    }
}
