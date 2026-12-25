# AI App Builder, admin AI control and GitHub build (NOT built now)

Answer to the question: the platform supports both. A Web App (ZIP with index.html, opened inside TS Agent) and an Android APK (downloaded). A web app is cheaper and safer to generate; an APK needs a build step.

Staged plan (each stage needs the owner's decision before the next):
1. Owner-only web app generator: the AI writes a static project (index.html, style.css) from name, colours and features; the owner reviews the files and publishes. No GitHub, no APK.
2. Owner-only APK build on the owner's own build system (GitHub Actions in the owner's repo, the token only on the server, a sandboxed build). The owner signs and checks each APK.
3. Buyer builds (only after 1 and 2 work): a paid order, the owner approves, then the build runs in the sandbox and the APK appears in the buyer's dashboard. Needs storage limits, abuse checks and the store rules.
4. AI admin control (orders, approvals, refunds, token changes): money, publishing and tokens stay with the owner's approval.
Reasons for the staging: an APK built from arbitrary user input can carry malware; a GitHub token used by an AI can be misused; payments need a payment provider and legal review.
