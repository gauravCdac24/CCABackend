package in.lms.cca.service.impl;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import com.itextpdf.html2pdf.ConverterProperties;
import com.itextpdf.html2pdf.HtmlConverter;
import com.itextpdf.html2pdf.resolver.font.DefaultFontProvider;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfOutline;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.filespec.PdfFileSpec;
import com.itextpdf.kernel.pdf.navigation.PdfExplicitDestination;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Image;

/**
 * Puts an application and its files together as one PDF: a cover with the
 * contents, the remarks, then every file in order.
 */
@Component
public class ApplicationPackageBuilder {

	private static final Logger logger = LoggerFactory.getLogger(ApplicationPackageBuilder.class);

	private static final String PORTAL_TITLE = "Licensing of Certifying Authorities and Dashboard for DSCs";

	private static final String LOGO = loadLogo();

	/** A value shown on the cover, or one line of a remark. */
	public record Entry(String label, String text) {
	}

	/** A remark, under the stage (scrutiny, audit...) it was given in. */
	public record Remark(String stage, String title, String by, String date, List<Entry> details) {
	}

	/** A file to include. Merging breaks an eSign, so signed files also keep their original attached. */
	public record Source(String group, String title, String fileName, Path path, boolean signed) {
	}

	private static final class Part {
		private final Source source;
		private byte[] pdf;
		private int pages;

		private Part(Source source) {
			this.source = source;
		}
	}

	public void build(String heading, List<Entry> cover, List<Remark> remarks, List<Source> sources, List<String> unavailable,
			Path target) throws IOException {
		List<Part> parts = new ArrayList<>();
		for (Source source : sources) {
			parts.add(read(source));
		}

		// The contents page lists page numbers that depend on its own length.
		byte[] front = renderFront(heading, cover, remarks, parts, unavailable, 0);
		int frontPages = 0;
		for (int attempt = 0; attempt < 3 && countPages(front) != frontPages; attempt++) {
			frontPages = countPages(front);
			front = renderFront(heading, cover, remarks, parts, unavailable, frontPages);
		}

		try (PdfDocument result = new PdfDocument(new PdfWriter(target.toString()))) {
			PdfOutline outline = result.getOutlines(false);
			append(result, outline, "Contents and remarks", front);
			for (Part part : parts) {
				if (part.pages > 0) {
					append(result, outline, part.source.title(), part.pdf);
				}
				if (part.pages == 0 || part.source.signed()) {
					attach(result, part.source);
				}
			}
			numberPages(result);
		}
	}

	private static String loadLogo() {
		try (InputStream logo = ApplicationPackageBuilder.class.getResourceAsStream("/images/ccalogo.png")) {
			return "data:image/png;base64," + Base64.getEncoder().encodeToString(logo.readAllBytes());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static Part read(Source source) {
		Part part = new Part(source);
		try {
			byte[] bytes = Files.readAllBytes(source.path());
			part.pdf = isPdf(bytes) ? bytes : imageToPdf(bytes);
			part.pages = countPages(part.pdf);
		} catch (Exception | LinkageError e) {
			// Password protected, damaged or not a page-like file: it goes in as an attachment.
			logger.warn("{} cannot be shown as pages: {}", source.fileName(), e.getMessage());
			part.pages = 0;
		}
		return part;
	}

	private static boolean isPdf(byte[] bytes) {
		return new String(bytes, 0, Math.min(bytes.length, 1024), StandardCharsets.ISO_8859_1).contains("%PDF-");
	}

	private static byte[] imageToPdf(byte[] bytes) {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		Image image = new Image(ImageDataFactory.create(bytes));
		try (Document document = new Document(new PdfDocument(new PdfWriter(out)), PageSize.A4)) {
			Rectangle area = document.getPageEffectiveArea(PageSize.A4);
			document.add(image.scaleToFit(area.getWidth(), area.getHeight() - 10));
		}
		return out.toByteArray();
	}

	private static PdfDocument open(byte[] pdf) throws IOException {
		return new PdfDocument(new PdfReader(new ByteArrayInputStream(pdf)).setUnethicalReading(true));
	}

	private static int countPages(byte[] pdf) throws IOException {
		try (PdfDocument document = open(pdf)) {
			return document.getNumberOfPages();
		}
	}

	private static void append(PdfDocument result, PdfOutline outline, String title, byte[] pdf) throws IOException {
		int first = result.getNumberOfPages() + 1;
		try (PdfDocument document = open(pdf)) {
			document.copyPagesTo(1, document.getNumberOfPages(), result);
		}
		outline.addOutline(title).addDestination(PdfExplicitDestination.createFit(result.getPage(first)));
	}

	private static void attach(PdfDocument result, Source source) throws IOException {
		PdfFileSpec file = PdfFileSpec.createEmbeddedFileSpec(result, Files.readAllBytes(source.path()), source.title(),
				source.fileName(), null, null);
		result.addFileAttachment(source.fileName(), file);
	}

	private static void numberPages(PdfDocument result) throws IOException {
		PdfFont font = PdfFontFactory.createFont(StandardFonts.HELVETICA);
		int total = result.getNumberOfPages();
		for (int number = 1; number <= total; number++) {
			PdfPage page = result.getPage(number);
			page.setIgnorePageRotationForContent(true);
			Rectangle size = page.getPageSizeWithRotation();
			String label = "Page " + number + " of " + total;
			new PdfCanvas(page, true).beginText().setFontAndSize(font, 8)
					.moveText(size.getRight() - 20 - font.getWidth(label, 8), size.getBottom() + 12).showText(label)
					.endText().release();
		}
	}

	private static byte[] renderFront(String heading, List<Entry> cover, List<Remark> remarks, List<Part> parts,
			List<String> unavailable, int offset) {
		StringBuilder html = new StringBuilder("<html><head><style>")
				.append("@page{size:A4;margin:45pt}body{font-family:Helvetica,Arial,sans-serif;font-size:10pt;color:#222}")
				.append("h1{font-size:17pt;color:#0b2f63;text-align:center;margin:0 0 4pt}")
				.append("h2{font-size:13pt;color:#0b2f63;border-bottom:1pt solid #0b2f63;margin:18pt 0 6pt}")
				.append("h3{font-size:11pt;margin:12pt 0 4pt}table{width:100%;border-collapse:collapse}")
				.append("td,th{border:.5pt solid #b5bfcc;padding:4pt 6pt;text-align:left;vertical-align:top}")
				.append("th{background:#e9eef5}.n{width:26pt}.p{width:60pt}.label{width:130pt;font-weight:bold}")
				.append(".sub{text-align:center;color:#555;margin:0 0 12pt}")
				.append(".r{border:.5pt solid #b5bfcc;padding:6pt 8pt;margin-bottom:6pt}.r p{margin:2pt 0}.m{color:#555}")
				.append(".brand{width:auto;margin:0 auto 14pt}.brand td{border:none;padding:0 5pt;vertical-align:middle}")
				.append(".brand img{width:32pt;height:32pt}.brand .name{font-size:14pt;font-weight:bold;color:#000}")
				.append("</style></head><body><table class='brand'><tr><td><img src='")
				.append(LOGO).append("'/></td><td class='name'>").append(PORTAL_TITLE).append("</td></tr></table>")
				.append("<h1>").append(escape(heading)).append("</h1>")
				.append("<p class='sub'>Prepared on ")
				.append(LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))).append(" by Controller of Certifying Authority</p><table>");
		for (Entry entry : cover) {
			html.append("<tr><td class='label'>").append(escape(entry.label())).append("</td><td>")
					.append(escape(entry.text())).append("</td></tr>");
		}
		html.append("</table><h2>Contents</h2><table><tr><th class='n'>No.</th><th>Document</th><th class='p'>Page</th></tr>");

		int number = 1;
		int page = offset + 1;
		String group = null;
		for (Part part : parts) {
			if (!part.source.group().equals(group)) {
				group = part.source.group();
				html.append("<tr><th colspan='3'>").append(escape(group)).append("</th></tr>");
			}
			html.append("<tr><td class='n'>").append(number++).append("</td><td>").append(escape(part.source.title()));
			if (part.pages == 0) {
				html.append(" (attached to this PDF as ").append(escape(part.source.fileName())).append(")");
			} else if (part.source.signed()) {
				html.append(" (signed original attached as ").append(escape(part.source.fileName())).append(")");
			}
			html.append("</td><td class='p'>").append(part.pages == 0 ? "-" : String.valueOf(page)).append("</td></tr>");
			page += part.pages;
		}
		html.append("</table>");

		if (!unavailable.isEmpty()) {
			html.append("<h2>Not available</h2><p>These could not be read from the system and are not included:</p><ul>");
			unavailable.forEach(title -> html.append("<li>").append(escape(title)).append("</li>"));
			html.append("</ul>");
		}

		html.append("<h2>Remarks</h2>");
		if (remarks.isEmpty()) {
			html.append("<p>No remarks are recorded.</p>");
		}
		String stage = null;
		for (Remark remark : remarks) {
			if (!text(remark.stage()).equals(stage)) {
				stage = text(remark.stage());
				html.append("<h3>").append(escape(stage)).append("</h3>");
			}
			html.append("<div class='r'><p><b>").append(escape(remark.title())).append("</b></p><p class='m'>");
			html.append(text(remark.by()).isEmpty() ? "" : "By " + escape(remark.by()));
			html.append(text(remark.by()).isEmpty() || text(remark.date()).isEmpty() ? "" : " | ");
			html.append(escape(remark.date())).append("</p>");
			for (Entry entry : remark.details() == null ? List.<Entry>of() : remark.details()) {
				html.append("<p><b>").append(escape(entry.label())).append(":</b> ")
						.append(escape(entry.text()).replace("\n", "<br/>")).append("</p>");
			}
			html.append("</div>");
		}
		html.append("</body></html>");

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		// Installed fonts are needed for remarks typed in Hindi; the bundled ones leave them out.
		ConverterProperties properties = new ConverterProperties()
				.setFontProvider(new DefaultFontProvider(true, true, true));
		HtmlConverter.convertToPdf(html.toString(), out, properties);
		return out.toByteArray();
	}

	private static String escape(String value) {
		return HtmlUtils.htmlEscape(text(value));
	}

	private static String text(String value) {
		return value == null ? "" : value.trim();
	}
}
