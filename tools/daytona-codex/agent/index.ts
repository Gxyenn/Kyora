import { Codex, type Thread, type ThreadItem, type ThreadOptions } from '@openai/codex-sdk'
import fs from 'node:fs/promises'

function formatItem(item: ThreadItem): string {
  if (item.type === 'command_execution') {
    const status = item.status === 'completed' && item.exit_code === 0 ? '✓' : '✗'
    return `🔨 ${status} Run: ${item.command}`
  }

  if (item.type === 'file_change') {
    return item.changes
      .map((change) => `📝 ${change.kind}: ${change.path}`)
      .join('\n')
  }

  if (item.type === 'agent_message') return item.text
  if (item.type === 'error') return `❌ ${item.message}`
  if (item.type === 'web_search') return `🌐 Search: ${item.query}`
  if (item.type === 'mcp_tool_call') return `🔧 MCP tool: ${item.tool}`

  if (item.type === 'todo_list') {
    return item.items
      .map((todo) => `- [${todo.completed ? 'x' : ' '}] ${todo.text}`)
      .join('\n')
  }

  return ''
}

async function main(): Promise<void> {
  const apiKey = process.env.OPENAI_API_KEY
  const prompt = process.env.PROMPT?.trim()

  if (!apiKey) throw new Error('OPENAI_API_KEY is missing in the sandbox.')
  if (!prompt) throw new Error('PROMPT is empty.')

  // Keep the API key out of the environment inherited by Codex-run commands.
  const codex = new Codex({ apiKey, env: {} })
  const threadFile = '/tmp/kyora-codex-thread-id'
  const previousThreadId = (await fs.readFile(threadFile, 'utf8').catch(() => '')).trim()

  const options: ThreadOptions = {
    workingDirectory: '/home/daytona/Kyora',
    skipGitRepoCheck: false,
    sandboxMode: 'workspace-write',
  }

  const thread: Thread = previousThreadId
    ? codex.resumeThread(previousThreadId, options)
    : codex.startThread(options)

  const { events } = await thread.runStreamed(prompt)

  for await (const event of events) {
    if (event.type === 'item.completed') {
      const output = formatItem(event.item).trim()
      if (output) console.log(output)
    } else if (event.type === 'turn.completed') {
      const usage = event.usage
      console.log(
        `Usage: cached=${usage.cached_input_tokens}, input=${usage.input_tokens}, output=${usage.output_tokens}`,
      )
    }
  }

  await fs.writeFile(threadFile, thread.id, 'utf8')
}

main().catch((error: unknown) => {
  console.error('Codex agent error:', error)
  process.exitCode = 1
})
