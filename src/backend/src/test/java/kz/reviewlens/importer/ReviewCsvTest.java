package kz.reviewlens.importer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import kz.reviewlens.exception.InvalidRequestException;
import kz.reviewlens.model.Language;
import kz.reviewlens.model.Platform;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReviewCsvTest {

    private static final String HEADER =
            "branch_external_id,source_platform,review_external_id,review_date,text,rating,language\n";

    private final ReviewCsvReader reader = new ReviewCsvReader();
    private final ReviewRowParser parser = new ReviewRowParser();

    @Test
    void readsAllFieldsAndKeepsText() throws Exception {
        ReviewRow row = parseFirst(HEADER
                + "BR-1,2gis,r-1,2026-10-01,\"Тамақ дәмді, но \"\"долго\"\"\nждали\",4.5,mixed_ru_kk\n");

        assertThat(row).isEqualTo(new ReviewRow(Platform.TWO_GIS, "r-1", LocalDate.of(2026, 10, 1),
                "Тамақ дәмді, но \"долго\"\nждали", new BigDecimal("4.5"), Language.MIXED_RU_KK, null));
    }

    @Test
    void optionalColumnsCanBeMissing() throws Exception {
        ReviewRow row = parseFirst("\uFEFFtext,review_date,source_platform,branch_external_id\n"
                + "Вкусно,2026-10-01,google,BR-1\n");

        assertThat(row.externalId()).isNull();
        assertThat(row.rating()).isNull();
        assertThat(row.language()).isEqualTo(Language.UNCERTAIN);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "BR-2,2gis,r-1,2026-10-01,Вкусно,5,ru | branch_external_id must be BR-1",
        "BR-1,yandex,r-1,2026-10-01,Вкусно,5,ru | source_platform must be one of: 2gis, google, dataset, other",
        "BR-1,2gis,r-1,01.10.2026,Вкусно,5,ru | review_date must look like 2026-10-01",
        "BR-1,2gis,r-1,2026-02-30,Вкусно,5,ru | review_date must look like 2026-10-01",
        "BR-1,2gis,r-1,2999-01-01,Вкусно,5,ru | review_date is in the future",
        "BR-1,2gis,r-1,,Вкусно,5,ru | review_date is empty",
        "BR-1,2gis,r-1,2026-10-01,Вкусно,6,ru | rating must be a number from 1 to 5",
        "BR-1,2gis,r-1,2026-10-01,Вкусно,5.5,ru | rating must be a number from 1 to 5",
        "BR-1,2gis,r-1,2026-10-01,Вкусно,5,en | language must be one of: ru, kk, mixed_ru_kk, uncertain",
        "BR-1,2gis,,2026-10-01,,5,ru | a review without text needs rating and review_external_id",
        "BR-1,2gis,r-1,2026-10-01 | the number of values does not match the header",
        "BR-1,2gis,r-1,,Вкусно,0,ru | review_date is empty; rating must be a number from 1 to 5",
    })
    void explainsWhatIsWrongInRow(String row, String reason) {
        assertThatThrownBy(() -> parseFirst(HEADER + row))
                .isInstanceOf(InvalidRowException.class)
                .hasMessage(reason);
    }

    @Test
    void tooLongTextIsRejected() {
        assertThatThrownBy(() -> parseFirst(HEADER + "BR-1,2gis,r-1,2026-10-01," + "а".repeat(5001) + ",5,ru"))
                .hasMessage("text is longer than 5000 characters");
    }

    @Test
    void wrongHeaderIsRejected() {
        assertInvalidFile("branch_external_id;source_platform;review_date;text\n", "Missing columns");
        assertInvalidFile("branch_external_id,source_platform,review_date\nBR-1,2gis,2026-10-01\n",
                "Missing columns: text");
        assertInvalidFile(HEADER.strip() + ",phone\n", "Unknown columns: phone");
        assertInvalidFile("text,text\n", "The header has empty or repeated column names");
        assertInvalidFile("", "Missing columns");
    }

    @Test
    void brokenFileIsRejected() {
        assertInvalidFile(HEADER, "The file has no reviews");
        assertInvalidFile(HEADER + "BR-1,2gis,r-1,2026-10-01,\"Вкусно,5,ru\n", "The file is not a valid CSV");
        assertThatThrownBy(() -> reader.read((HEADER + "Вкусно").getBytes(Charset.forName("windows-1251"))))
                .hasMessage("The file must be saved in UTF-8");
    }

    @Test
    void numberOfRowsIsLimited() {
        String row = "BR-1,2gis,r-1,2026-10-01,Вкусно,5,ru\n";

        assertThat(reader.read(bytes(HEADER + row.repeat(10_000)))).hasSize(10_000);
        assertInvalidFile(HEADER + row.repeat(10_001), "The file has more than 10000 reviews");
    }

    private void assertInvalidFile(String content, String message) {
        assertThatThrownBy(() -> reader.read(bytes(content)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageStartingWith(message);
    }

    private ReviewRow parseFirst(String content) throws InvalidRowException {
        return parser.parse(reader.read(bytes(content)).getFirst(), "BR-1");
    }

    private byte[] bytes(String content) {
        return content.getBytes(StandardCharsets.UTF_8);
    }
}
