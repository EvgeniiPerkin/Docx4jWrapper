package ru.dev.docx4j_wrapper.adapter.docx4j;

import java.util.Objects;

import org.docx4j.jaxb.Context;
import org.docx4j.wml.Body;
import org.docx4j.wml.ObjectFactory;
import org.docx4j.wml.P;
import org.docx4j.wml.PPr;
import org.docx4j.wml.SectPr;

import ru.dev.docx4j_wrapper.core.DocumentContext;
import ru.dev.docx4j_wrapper.settings.PageNumberSettings;
import ru.dev.docx4j_wrapper.settings.SectionSettings;
import ru.dev.docx4j_wrapper.settings.enums.SectionBreak;

/**
 * Применяет {@link SectionSettings} к {@code w:sectPr}: первая секция
 * ({@code applyFirstSection}) и добавление последующих ({@code addSection}).
 */
public final class Docx4jSectionApplier {

    private final PageLayoutApplier pageLayoutApplier;
    private final Docx4jBorderApplier borderApplier;
    private final Docx4jHeaderFooterApplier headerFooterApplier;
    private final Docx4jPageNumberApplier pageNumberApplier;

    public Docx4jSectionApplier() {
        this(new Docx4jPageLayoutApplier(), new Docx4jBorderApplier());
    }

    @SuppressWarnings("deprecation")
    public Docx4jSectionApplier(
            PageLayoutApplier pageLayoutApplier,
            Docx4jBorderApplier borderApplier) {

        this(pageLayoutApplier, borderApplier, new Docx4jHeaderFooterApplier());
    }

    /**
     * Создаёт applier секций с заданным content-applier'ом для
     * колонтитулов.
     *
     * <p>Передавайте {@link Docx4jContentApplier}, созданный через
     * {@link Docx4jContentApplier#Docx4jContentApplier(
     * ru.dev.docx4j_wrapper.core.DocumentContext, java.util.Set)},
     * чтобы абзацы внутри header/footer проверялись по живому реестру
     * стилей документа и изображения имели общий счётчик id.</p>
     */
    public Docx4jSectionApplier(
            PageLayoutApplier pageLayoutApplier,
            Docx4jBorderApplier borderApplier,
            Docx4jContentApplier contentApplier) {

        this(pageLayoutApplier, borderApplier,
                new Docx4jHeaderFooterApplier(contentApplier));
    }

    private Docx4jSectionApplier(
            PageLayoutApplier pageLayoutApplier,
            Docx4jBorderApplier borderApplier,
            Docx4jHeaderFooterApplier headerFooterApplier) {

        this.pageLayoutApplier = Objects.requireNonNull(
            pageLayoutApplier,
            "PageLayoutApplier must not be null");

        this.borderApplier = Objects.requireNonNull(
            borderApplier,
            "Docx4jBorderApplier must not be null");

        this.headerFooterApplier = Objects.requireNonNull(
            headerFooterApplier,
            "Docx4jHeaderFooterApplier must not be null");

        this.pageNumberApplier = new Docx4jPageNumberApplier();
    }

    /**
     * Applies settings to the first section of the document.
     * Does not create a section break.
     */
    public void applyFirstSection(
            SectionSettings settings,
            DocumentContext context) {

        Objects.requireNonNull(settings, "SectionSettings must not be null");
        Objects.requireNonNull(context, "DocumentContext must not be null");

        applySectionProperties(settings, context);
    }

    /**
     * Adds a new section after the current document content.
     *
     * The section break type is stored in the previous section's SectPr.
     */
    public void addSection(
            SectionSettings settings,
            DocumentContext context) {
                
        Objects.requireNonNull(settings, "SectionSettings must not be null");
        Objects.requireNonNull(settings.getPageSettings(), "PageSettings must not be null");
        Objects.requireNonNull(context, "DocumentContext must not be null");

        SectionBreak sectionBreak = Objects.requireNonNull(
            settings.getSectionBreak(),
            "SectionBreak must not be null");

        ObjectFactory factory = Context.getWmlObjectFactory();

        Body body = context.getMainDocumentPart()
            .getJaxbElement()
            .getBody();

        SectPr previousSectPr = body.getSectPr();

        if (previousSectPr == null) {
            throw new IllegalStateException("The document does not contain section properties");
        }

        // The break type belongs to the section that ends here.
        previousSectPr.setType(createSectionType(sectionBreak, factory));

        // Move the previous section properties to a paragraph
        // at the end of the previous section.
        P sectionEndParagraph = factory.createP();
        PPr paragraphProperties = factory.createPPr();

        paragraphProperties.setSectPr(previousSectPr);
        sectionEndParagraph.setPPr(paragraphProperties);

        body.getContent().add(sectionEndParagraph);

        // The body-level SectPr always describes the last section.
        SectPr newSectPr = factory.createSectPr();
        body.setSectPr(newSectPr);

        // Apply page and border settings to the newly created section.
        applySectionProperties(settings, context);
    }

    private void applySectionProperties(
            SectionSettings settings,
            DocumentContext context) {

        if (settings.getPageSettings() == null) {
            throw new IllegalArgumentException(
                    "PageSettings must not be null");
        }

        pageLayoutApplier.apply(settings.getPageSettings(), context);

        if (settings.getPageSettings().getBorder() != null) {
            borderApplier.apply(
                settings.getPageSettings().getBorder(),
                context);
        }

        if (settings.getHeaderFooterContent() != null) {
            SectPr sectPr = context.getMainDocumentPart()
                    .getJaxbElement()
                    .getBody()
                    .getSectPr();
            headerFooterApplier.apply(
                settings.getHeaderFooterContent(),
                context.getMainDocumentPart(),
                sectPr);
        }

        PageNumberSettings pageNumber = settings.getPageSettings().getPageNumber();
        if (pageNumber != null) {
            SectPr sectPr = context.getMainDocumentPart()
                    .getJaxbElement()
                    .getBody()
                    .getSectPr();
            pageNumberApplier.applyPgNumType(pageNumber, sectPr);
            pageNumberApplier.applyPageNumberField(
                    pageNumber,
                    context.getMainDocumentPart(),
                    sectPr);
        }
    }

    private SectPr.Type createSectionType(
            SectionBreak sectionBreak,
            ObjectFactory factory) {

        SectPr.Type type = factory.createSectPrType();

        switch (sectionBreak) {
            case NEXT_PAGE:
                type.setVal("nextPage");
                break;
            case CONTINUOUS:
                type.setVal("continuous");
                break;
            case EVEN_PAGE:
                type.setVal("evenPage");
                break;
            case ODD_PAGE:
                type.setVal("oddPage");
                break;
            default:
                throw new IllegalArgumentException(
                        "Unsupported section break: " + sectionBreak);
        }

        return type;
    }
}
