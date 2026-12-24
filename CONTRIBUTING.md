# Contributing

## Branches
`main` always has to build. Work goes to a separate branch named `type/issue-short-name`, for example `feat/27-csv-import` or `docs/4-literature-review`.

Types: `feat`, `fix`, `docs`, `chore`.

## Commits
Format: `type(scope): what was done (#issue)`, in English, in the imperative mood.

```
feat(backend): add health endpoint (#17)
fix(import): count duplicates correctly (#28)
docs(api): describe import errors (#19)
```

Types: `feat`, `fix`, `docs`, `test`, `refactor`, `chore`.

## Pull requests
1. Open the pull request into `main` and fill in the template. `Closes #N` closes the issue after the merge.
2. Wait for CI to pass.
3. The other team member reviews it. Changes in `docs/openapi.yaml` need approval from both.
4. Merge and delete the branch.

Never commit `.env`, passwords, real customer data or trained models.
