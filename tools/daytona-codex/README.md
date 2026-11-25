# Kyora Codex Agent (Daytona)

A terminal coding agent for the **Kyora** repository, powered by the OpenAI Codex SDK and isolated in a Daytona sandbox.

## What it does

- Creates a fresh Daytona sandbox for each session.
- Checks out the `tw-upadte` branch of `Gxyenn/Kyora`.
- Runs Codex with workspace-write permissions in the sandbox.
- Streams command and file-change events into the terminal.
- Keeps one Codex thread across prompts in the same session.
- Exports the sandbox changes as `output/kyora.patch` after each prompt and on exit.
- Deletes the sandbox after exporting the final patch.

The clone uses a shallow, blob-filtered sparse checkout. The committed release keystore at `app/kyora-release.jks` is deliberately excluded from the sandbox.

## Requirements

- Node.js **22.15 or newer** (required by Daytona SDK 2.x).
- A Daytona account and API key.
- An OpenAI API key with API access (ChatGPT subscription access is not an API key).

## Setup

From this directory:

```bash
cp .env.example .env
```

Set `DAYTONA_API_KEY` in `.env`.

### Recommended: use a Daytona Secret

This keeps the raw OpenAI key out of the sandbox environment. The Secret is restricted to `api.openai.com`.

1. Temporarily set `SANDBOX_OPENAI_API_KEY` in `.env`.
2. Keep `DAYTONA_OPENAI_SECRET_NAME=openai-api-key`.
3. Run:

   ```bash
   npm install
   npm run create-secret
   ```

4. Remove `SANDBOX_OPENAI_API_KEY` from `.env`. Keep the Secret name configured.

If you already created the Secret in Daytona, skip this step.

### Alternative: raw key injection

Set `SANDBOX_OPENAI_API_KEY` in `.env` and leave `DAYTONA_OPENAI_SECRET_NAME` empty. This is easier to start with, but the raw key is readable by code running in the sandbox. Prefer the Daytona Secret method.

## Run

```bash
npm install
npm run start
```

Enter tasks in the terminal. Example:

```text
Audit the project architecture and report the highest-risk bugs. Do not edit files yet.
```

Use Ctrl+C to export the final patch and clean up the sandbox.

## Apply the changes

The agent does not push to GitHub automatically. Review the generated patch, then apply it from the root of your local Kyora checkout on the same branch:

```bash
git switch tw-upadte
git apply tools/daytona-codex/output/kyora.patch
git diff
```

Commit and push only after reviewing the changes.

## Important limitations

- The agent can edit Kotlin, Gradle, backend, and other project files in its sandbox.
- Daytona preview links are for running web services. They do not render Android APKs in a browser.
- Building the Android app may require JDK 17 and Android SDK components; the default TypeScript sandbox is not guaranteed to have the Android toolchain preinstalled.
- The sandbox has no Git remote configured, so the agent cannot push changes directly.
- The project repository currently contains a release keystore. The launcher intentionally excludes that file from the sandbox checkout. Keep signing credentials out of coding-agent workspaces and rotate them if they have been exposed.

## Security

The Codex thread runs with `workspace-write`, not unrestricted host access. Still, the agent can execute commands and install packages inside the isolated sandbox. Review prompts and generated patches before applying them. Never place production credentials, database passwords, or signing keys in the sandbox.
