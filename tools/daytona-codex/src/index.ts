import { Daytona } from '@daytona/sdk'
import dotenv from 'dotenv'
import { createInterface } from 'node:readline'
import { mkdirSync, readFileSync } from 'node:fs'
import { resolve } from 'node:path'

dotenv.config()

const REPOSITORY_URL = 'https://github.com/Gxyenn/Kyora.git'
const PROJECT_BRANCH = 'tw-upadte'
const PROJECT_DIR = '/home/daytona/Kyora'
const AGENT_DIR = '/tmp/kyora-codex-agent'

function shellEnv(name: string, value: string): string {
  const encoded = Buffer.from(value, 'utf8').toString('base64')
  return `${name}="$(printf '%s' '${encoded}' | base64 --decode)"`
}

async function exportPatch(sandbox: any): Promise<void> {
  const outputDir = resolve(process.cwd(), 'output')
  mkdirSync(outputDir, { recursive: true })

  const command = [
    `cd ${PROJECT_DIR}`,
    'git add -N .',
    "git diff --binary -- . ':(exclude).codex/' ':(exclude)app/kyora-release.jks' > /home/daytona/kyora.patch",
  ].join(' && ')

  await sandbox.process.executeCommand(command)
  await sandbox.fs.downloadFile('/home/daytona/kyora.patch', resolve(outputDir, 'kyora.patch'))
  console.log('\nPatch exported to tools/daytona-codex/output/kyora.patch')
  console.log('Apply it from the repository root with: git apply tools/daytona-codex/output/kyora.patch')
}

async function runPrompt(prompt: string, sandbox: any): Promise<void> {
  const sessionId = `kyora-codex-${Date.now()}`
  await sandbox.process.createSession(sessionId)

  try {
    const command = await sandbox.process.executeSessionCommand(sessionId, {
      command: `${shellEnv('PROMPT', prompt)} npm exec --prefix ${AGENT_DIR} tsx -- ${AGENT_DIR}/index.ts`,
      runAsync: true,
    })

    if (!command.cmdId) throw new Error('Daytona did not return a command ID.')

    await sandbox.process.getSessionCommandLogs(
      sessionId,
      command.cmdId,
      (stdout: string) => process.stdout.write(stdout),
      (stderr: string) => process.stderr.write(stderr),
    )
  } finally {
    await sandbox.process.deleteSession(sessionId).catch(() => undefined)
  }

  await exportPatch(sandbox)
}

async function main(): Promise<void> {
  const daytonaKey = process.env.DAYTONA_API_KEY
  const openAiKey = process.env.SANDBOX_OPENAI_API_KEY
  const secretName = process.env.DAYTONA_OPENAI_SECRET_NAME?.trim()

  if (!daytonaKey) throw new Error('DAYTONA_API_KEY is required. Copy .env.example to .env.')
  if (!secretName && !openAiKey) {
    throw new Error('Configure DAYTONA_OPENAI_SECRET_NAME or SANDBOX_OPENAI_API_KEY in .env.')
  }

  const daytona = new Daytona({ apiKey: daytonaKey })
  let sandbox: any

  try {
    console.log('Creating Daytona sandbox...')
    sandbox = secretName
      ? await daytona.v0.create({
          language: 'typescript',
          secrets: { OPENAI_API_KEY: secretName },
        })
      : await daytona.v0.create({
          language: 'typescript',
          envVars: { OPENAI_API_KEY: openAiKey! },
        })

    console.log(`Cloning Kyora branch "${PROJECT_BRANCH}"...`)
    const cloneCommand = [
      `git clone --depth 1 --filter=blob:none --no-checkout --branch ${PROJECT_BRANCH} --single-branch ${REPOSITORY_URL} ${PROJECT_DIR}`,
      `cd ${PROJECT_DIR}`,
      'git sparse-checkout init --no-cone',
      "printf '/*\\n!/app/kyora-release.jks\\n' > .git/info/sparse-checkout",
      `git checkout ${PROJECT_BRANCH}`,
      'git remote remove origin',
      "printf '\\n/.codex/\\n' >> .git/info/exclude",
    ].join(' && ')

    const cloneResult = await sandbox.process.executeCommand(cloneCommand, undefined, undefined, 600)
    if (cloneResult.exitCode !== 0) {
      throw new Error(cloneResult.result || 'Could not clone the configured repository branch.')
    }

    const preview = await sandbox.getPreviewLink(1234)
    const previewPattern = preview.url.replace('1234', 'PORTNUMBER')
    const systemPrompt = [
      'You are a coding agent working inside a Daytona sandbox.',
      `The Kyora repository is at ${PROJECT_DIR}.`,
      'Make changes only inside this repository unless the user explicitly asks otherwise.',
      'Use workspace-write sandbox permissions. Ask before destructive operations or changes outside the workspace.',
      'Do not access, recreate, or modify app/kyora-release.jks. It is intentionally excluded from the sandbox checkout.',
      'Do not print, copy, or expose API keys or other secrets.',
      `When starting a local web service, bind to 0.0.0.0; Daytona preview URLs follow this pattern: ${previewPattern}`,
      'Kyora is an Android Gradle project. Browser previews apply only to web services; do not claim an APK can be previewed in a browser.',
      'Before finishing, run relevant checks and summarize changed files and any checks that could not run.',
    ].join(' ')

    await sandbox.fs.createFolder(`${PROJECT_DIR}/.codex`, '755')
    await sandbox.fs.uploadFile(
      Buffer.from(`developer_instructions = ${JSON.stringify(systemPrompt)}\n`, 'utf8'),
      `${PROJECT_DIR}/.codex/config.toml`,
    )

    console.log('Uploading Codex agent...')
    await sandbox.fs.createFolder(AGENT_DIR, '755')
    await sandbox.fs.uploadFile(
      readFileSync(resolve(process.cwd(), 'agent/index.ts')),
      `${AGENT_DIR}/index.ts`,
    )
    await sandbox.fs.uploadFile(
      readFileSync(resolve(process.cwd(), 'agent/package.json')),
      `${AGENT_DIR}/package.json`,
    )

    const install = await sandbox.process.executeCommand(
      `npm install --prefix ${AGENT_DIR} --no-audit --no-fund`,
      undefined,
      undefined,
      600,
    )
    if (install.exitCode !== 0) throw new Error(install.result || 'Codex agent dependency installation failed.')

    console.log('\nKyora Codex agent is ready.')
    console.log('Type a task and press Enter. Ctrl+C exports a patch and deletes the sandbox.')
    console.log('Example: "Audit the Android project and report build issues without changing files."\n')

    const rl = createInterface({ input: process.stdin, output: process.stdout })
    rl.on('SIGINT', () => rl.close())

    try {
      for await (const line of rl) {
        const prompt = line.trim()
        if (!prompt) continue
        try {
          await runPrompt(prompt, sandbox)
        } catch (error) {
          console.error('Prompt failed:', error)
        }
      }
    } finally {
      rl.close()
    }
  } finally {
    if (sandbox) {
      console.log('\nExporting final patch and cleaning up sandbox...')
      await exportPatch(sandbox).catch((error) => console.error('Final patch export failed:', error))
      await sandbox.delete().catch((error: unknown) => console.error('Sandbox cleanup failed:', error))
    }
  }
}

main().catch((error: unknown) => {
  console.error('Startup failed:', error)
  process.exitCode = 1
})
