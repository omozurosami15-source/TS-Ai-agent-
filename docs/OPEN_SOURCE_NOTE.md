# Using the two uploaded projects

- claude-relay-service (MIT): it shares one Claude subscription among several people. That breaks the AI provider's terms and risks the accounts. TS Agent does not use it, and no code from it is copied.
- n8n (Sustainable Use License, not MIT): its code is not copied into TS Agent. TS Agent uses n8n as a separate service, through its webhook, which is allowed for the owner's own use. Selling it or offering it as a service needs a licence check first.
- What TS Agent takes from n8n is the idea: a workflow the agent can call. That is built in the app's own code (N8nBridge) and the agent can use it as the tool "n8n".
