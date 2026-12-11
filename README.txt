131 replacement test methods. Draft, not compiled or live verified. Default mutation disabled; negative Save also gated because unexpected acceptance can create data. Enabled runs leave QA_ records; cleanup not implemented. Missing: complete subcategory mappings, CSV imports, bulk update execution, sorting/pagination, export parsing, all column combinations, exact duplicate message, field-specific validation, details/relationships. Existing column methods retained with scoped header locator. Review before use.

ASCON QA Studio
----------------
The React console runs with Node.js 20.12 or later and the existing Java,
Maven, and Playwright installation. Run these commands from the repository root.

  cd frontend
  npm ci
  npm run dev

Open http://192.168.11.231:5173 or http://asconznmstesting.com:5173 when the
hostname points to this machine. Sign in as admin with the initial password
set for this project. Sessions expire after eight hours and can be ended
from the Sign out button. To use a different address or port, set
QA_STUDIO_HOST and QA_STUDIO_PORT. For a production build, run npm run build
followed by npm start from the frontend directory.

Accounts and sessions are stored in MariaDB. By default, sign-in starts a
dedicated MariaDB instance using the installed mariadbd, mariadb-install-db,
and mariadb commands. Its private socket and data live in frontend/.studio-db.
To use an existing MariaDB or MySQL schema, set QA_STUDIO_DB_URL in
frontend/.env.local or the shell environment. The database account must be
able to create tables and read and write data in that schema. Set
QA_STUDIO_ADMIN_PASSWORD before the first sign-in to choose a different
initial admin password for a fresh database.

Enter a website URL to discover up to six pages on its origin. The default
checks verify page view and primary heading name. Select modules or
individual checks before running the plan. AI integration is under maintenance.
Website discovery reads pages without submitting forms. Sites that depend
on remote scripts or login can require an existing authenticated suite.

Project Suites runs the existing Maven modules with the environment's
credentials and configuration, including any configured data mutations.
Choose Browser mode when starting a run. Headless is the default. Watch live
shows the test browser in Job activity on the device that started the run.
Both modes run on the QA Studio host without opening a desktop window.
Shared suite sign-in retries temporary server errors up to two times before
reporting the sign-in failure. The default sign-in endpoint is /api/auth/login.
If a deployment uses a different endpoint, set login.request.path in its
environment properties file.
Direct Maven runs also read the selected profile's credentials from
environments/local.env or environments/testing.env when ASCON_USERNAME
or ASCON_PASSWORD is absent from the shell. Keep each value as a literal
assignment in the appropriate file. Both profiles enable Asset List mutations
through assetlist.allow.mutations in their properties files.
Run History opens the same HTML, PDF, CSV, Excel and JSON files produced
by the Java report generators. Test plans and job metadata are stored in
reports/.studio, and CLI runs also appear in the history through their JSON
reports. The Requester IP column shows the address that started each new
UI run. The Result column lists any skipped cases alongside the run status.
Use the result and environment filters to find Local or Testing runs.
In Job activity, Skip remaining tests lets the current test finish and
records the remaining cases as skipped in the reports.

Run diagnostics
---------------
Each TestNG report directory contains its own logs folder. The automation
writes the execution timeline, backend logs, and database checks to that
folder. The HTML report embeds the browser event logs and snapshots when
available. The logs can be opened or downloaded from the shared HTML file.
Failed tests, uncaught page errors, and HTTP 5xx
responses also produce browser-evidence.png, a snapshot of recent console
and network events. The usual page
screenshot remains separate. The run's logs folder also contains the original files.

Browser logs capture timestamps, console output, browser errors, requests,
response status codes, and network failures. Request and response bodies,
headers, and URL query strings are omitted. Treat reports as internal
test evidence. Use test-only accounts and review artifacts before sharing.

Backend: Set ASCON_DIAGNOSTICS_BACKEND_LOG to the readable path of an
application log file made available by the backend owner. At run end,
the framework saves the bytes appended since the run started under
logs/backend. Check status.jsonl for missing sources or file rotation.
Provide a stable file or an export covering the whole run for complete
evidence. The backend owner controls what the application logs.

Database: Use a read-only test database account and add its JDBC driver
to the test runtime classpath. Set ASCON_DIAGNOSTICS_DB_URL,
ASCON_DIAGNOSTICS_DB_USER, and ASCON_DIAGNOSTICS_DB_PASSWORD in the test
environment. Set diagnostics.db.asset.lookup in that environment's
properties to a SELECT that returns the creation timestamp as the first
column and accepts two parameters in order: asset name, serial number.
Example SQL to adapt to the approved schema:
  SELECT created_at FROM assets WHERE asset_name = ? AND serial_number = ?
Only submissions registered with TestAssetRegistry are checked, including
attempts whose UI verification failed. A FOUND entry reports the stored
creation time. A NOT_FOUND entry means no matching row was visible at
run end. With no source configured, backend and database status files
show NOT_CONFIGURED. Capture does not enable write tests by itself.
