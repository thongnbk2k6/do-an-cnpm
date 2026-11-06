# Database migrations

The backend uses PostgreSQL, Spring Data JPA and Flyway. Configure `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`; Hibernate uses `ddl-auto: validate` and must not create or alter the schema.

- `V1__init_schema.sql` is the original schema. Do not edit an applied migration.
- `V2__pcbuilder_extensions.sql` adds build version/timestamps, nullable `build_item.category`, compatibility-rule metadata and the initial rule rows.
- `V3__backfill_build_item_category.sql` maps existing product categories to Builder category codes, fails if existing rows cannot be represented, then makes `build_item.category` non-null.
- `V4__add_rule_test_cases.sql` stores administrator rule test cases.
- `V5__recommendation_extensions.sql` extends the existing recommendation table with results, timestamps, versioning and guest ownership. It allows guided requests without a prompt and widens status for `NEEDS_CONFIRMATION`. Existing inputs remain available through `FALLBACK`; legacy guest rows without an ownership token are inaccessible.

Run Flyway against a disposable PostgreSQL database before deploying V3 to an existing installation; the migration intentionally fails when old build items refer to unsupported catalog categories.
