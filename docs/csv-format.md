# CSV format for reviews

One file contains reviews of one branch. Example: [examples/reviews.csv](examples/reviews.csv).

## File

- Encoding is UTF-8, with or without BOM.
- Columns are separated by commas. Text with a comma, a quote or a line break is put in double quotes, a quote inside is doubled: `"He said ""wait"""`.
- The first row is the header. Column order does not matter, unknown columns are an error.
- Up to 5 MB and 10 000 reviews.

## Columns

| Column | Required | Rule |
|---|---|---|
| `branch_external_id` | yes | code of the branch, the same as the branch selected for the upload |
| `source_platform` | yes | `2gis`, `google`, `dataset` or `other` |
| `review_external_id` | recommended | id of the review on the platform, up to 255 characters |
| `review_date` | yes | `YYYY-MM-DD`, the date in Astana, not in the future |
| `text` | yes, if there is no rating | original text up to 5000 characters, never translated or corrected |
| `rating` | no | from 1 to 5, one decimal digit is allowed: `4` or `4.5` |
| `language` | no | `ru`, `kk`, `mixed_ru_kk` or `uncertain` (default) |
| `author` | no | up to 255 characters |

Optional columns can be left out of the file. The adapter has to convert a rating with another scale to 1-5.

A review without text needs both `rating` and `review_external_id`. It is saved but not sent to the ML service.

## Errors and duplicates

If the file cannot be read or the header is wrong, nothing is imported. If only some rows are wrong, they are rejected with the row number and the reason, and the rest are saved. The header is row 1, as in a spreadsheet.

A review that is already saved is skipped and counted as a duplicate:

- with `review_external_id`: the same platform and id in this branch;
- without it: the same text, date and branch. Case and extra spaces are ignored.
