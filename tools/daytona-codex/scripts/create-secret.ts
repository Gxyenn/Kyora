import { Daytona } from '@daytona/sdk'
import dotenv from 'dotenv'

dotenv.config()

async function main(): Promise<void> {
  const apiKey = process.env.DAYTONA_API_KEY
  const value = process.env.SANDBOX_OPENAI_API_KEY
  const name = process.env.DAYTONA_OPENAI_SECRET_NAME || 'openai-api-key'

  if (!apiKey) throw new Error('DAYTONA_API_KEY is required.')
  if (!value) throw new Error('Set SANDBOX_OPENAI_API_KEY temporarily in .env to create the Daytona Secret.')

  const daytona = new Daytona({ apiKey })
  await daytona.v0.secret.create({
    name,
    value,
    hosts: ['api.openai.com'],
  })

  console.log(`Daytona Secret "${name}" created. Remove SANDBOX_OPENAI_API_KEY from .env; the agent will use the Secret mapping.`)
}

main().catch((error: unknown) => {
  console.error('Could not create Daytona Secret:', error)
  process.exitCode = 1
})
