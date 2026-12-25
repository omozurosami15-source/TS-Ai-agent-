# n8n with TS Agent (owner's own n8n server)

1. Run n8n on your own server (Docker is the simplest: the n8n docs have the command).
2. In n8n: Workflows > Import from file > choose ts-agent-webhook.json. Then publish it (Active).
3. Copy the production webhook URL (it looks like https://your-n8n/webhook/ts-agent). It must be https.
4. Optional: add an IF node that checks the header X-TS-Secret equals your secret, before the reply. Do this before using real workflows.
5. In TS Agent: Profile > n8n অটোমেশন. Paste the URL and the secret, press সেভ, then পরীক্ষা করো.
6. Replace the "Make reply" node with your real steps (Telegram, Gmail, Google Drive, a sheet, etc.). The app shows the answer the workflow returns in its "reply" field.

Note: the app sends only the event name, the text you wrote, the app name and version. Keep private data out of the text.
