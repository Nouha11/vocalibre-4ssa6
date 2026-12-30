package tn.esprit.speakup.certificationservice.services;

import com.google.zxing.*;
import com.google.zxing.qrcode.QRCodeWriter;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.esprit.speakup.certificationservice.entities.Attestation;
import java.io.*;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
public class AttestationPdf {
    private final String base;
    private static final int NAVY = 0x122B45, TEAL = 0x006F69, GOLD = 0xDEAD57;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public AttestationPdf(@Value("${certification.public-url:http://localhost:8089}") String url) {
        base = url.replaceFirst("/+$", "");
    }

    private void color(PDPageContentStream c, int rgb) throws IOException {
        c.setNonStrokingColor(new java.awt.Color(rgb));
    }

    private void box(PDPageContentStream c, int rgb, float x,float y,float w,float h) throws IOException {
        color(c,rgb);
        c.addRect(x,y,w,h);
        c.fill();
    }

    private void line(PDPageContentStream c, PDFont font, int rgb, float x, float y,
                      float size, float width, String text) throws IOException {
        color(c,rgb);
        c.beginText();
        c.setFont(font, Math.min(size, width * 1000 / Math.max(1,font.getStringWidth(text))));
        c.newLineAtOffset(x,y);
        c.showText(text);
        c.endText();
    }

    public byte[] render(Attestation a) throws IOException {
        try (var doc = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            var page = new PDPage(new PDRectangle(842,595));
            doc.addPage(page);
            var bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            var regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            var serif = new PDType1Font(Standard14Fonts.FontName.TIMES_ROMAN);
            try (var c = new PDPageContentStream(doc,page)) {
                box(c,0xFCFAF4,0,0,842,595);
                box(c,NAVY,610,0,232,595);
                box(c,GOLD,610,0,5,595);
                box(c,TEAL,54,513,7,26);
                line(c,bold,NAVY,72,516,22,310,"VOCALIBRE");
                line(c,bold,TEAL,54,445,12,470,"ÉVALUATION LINGUISTIQUE    /    CECRL");
                line(c,serif,NAVY,52,384,52,518,"Attestation de niveau");
                box(c,GOLD,54,353,70,3);
                line(c,regular,NAVY,54,311,15,500,"Vocalibre atteste que le titulaire du compte");
                String name = a.getNomApprenant().replaceAll("[^ -~À-ÿ]", "?");
                line(c,bold,TEAL,54,264,28,507,name);
                String langue = a.getLangue().name().equals("FR") ? "français" : "anglais";
                line(c,regular,NAVY,54,220,17,510,"a validé le niveau " + a.getNiveauAtteint() + " en " + langue + ".");
                line(c,regular,NAVY,54,192,12,520,"Cadre européen commun de référence pour les langues");
                box(c,0xC9D4D0,54,134,502,1);
                line(c,bold,TEAL,54,105,10,200,"DATE DE DÉLIVRANCE");
                line(c,bold,TEAL,309,105,10,220,"NUMÉRO D'ATTESTATION");
                line(c,regular,NAVY,54,78,16,220,DATE.format(a.getDateEmission()));
                line(c,regular,NAVY,309,78,16,240,a.getNumero());
                line(c,bold,GOLD,677,510,12,150,"NIVEAU CECRL");
                line(c,serif,0xFFFFFF,662,383,112,150,a.getNiveauAtteint().name());
                line(c,bold,0xFFFFFF,689,330,14,132,langue.toUpperCase(java.util.Locale.ROOT));
                drawQr(c,base + "/api/attestations/controle/" + a.getCodeVerification());
                line(c,regular,0xFFFFFF,651,83,12,170,"Scannez pour vérifier le statut");
            }
            doc.save(bytes);
            return bytes.toByteArray();
        }
    }

    private void drawQr(PDPageContentStream c, String url) throws IOException {
        try {
            var matrix = new QRCodeWriter().encode(url,BarcodeFormat.QR_CODE,1,1,Map.of(EncodeHintType.MARGIN,4));
            float step = 156f / matrix.getWidth();
            box(c,0xFFFFFF,650,111,156,156);
            color(c,0);
            for (int row=0;row<matrix.getHeight();row++) {
                for (int col=0;col<matrix.getWidth();col++) {
                    if (matrix.get(col,row)) c.addRect(650+step*col,267-step*(row+1),step,step);
                }
            }
            c.fill();
        } catch (WriterException e) {
            throw new IOException("Encodage QR impossible",e);
        }
    }
}