export type InlineToken =
  | { type: 'text'; value: string }
  | { type: 'bold'; value: string }
  | { type: 'italic'; value: string }
  | { type: 'code'; value: string }

export type MarkdownBlock =
  | { type: 'heading'; level: 1 | 2 | 3; inlines: InlineToken[] }
  | { type: 'paragraph'; lines: InlineToken[][] }
  | { type: 'ul'; items: InlineToken[][] }
  | { type: 'ol'; items: { marker: string; inlines: InlineToken[] }[] }

const INLINE_PATTERN = /(`[^`\n]+`|\*\*[^*\n]+?\*\*|__[^_\n]+?__|\*(?!\s)[^*\n]+?(?<!\s)\*)/g

export function parseInlineMarkdown(text: string): InlineToken[] {
  if (!text) return []
  const tokens: InlineToken[] = []
  let lastIndex = 0
  INLINE_PATTERN.lastIndex = 0
  for (let match = INLINE_PATTERN.exec(text); match !== null; match = INLINE_PATTERN.exec(text)) {
    if (match.index > lastIndex) {
      tokens.push({ type: 'text', value: text.slice(lastIndex, match.index) })
    }
    const segment = match[0]
    if (segment.startsWith('`') && segment.endsWith('`')) {
      tokens.push({ type: 'code', value: segment.slice(1, -1) })
    } else if (
      (segment.startsWith('**') && segment.endsWith('**')) ||
      (segment.startsWith('__') && segment.endsWith('__'))
    ) {
      tokens.push({ type: 'bold', value: segment.slice(2, -2) })
    } else if (segment.startsWith('*') && segment.endsWith('*')) {
      tokens.push({ type: 'italic', value: segment.slice(1, -1) })
    } else {
      tokens.push({ type: 'text', value: segment })
    }
    lastIndex = match.index + segment.length
  }
  if (lastIndex < text.length) {
    tokens.push({ type: 'text', value: text.slice(lastIndex) })
  }
  return tokens
}

export function parseMarkdownBlocks(source: string): MarkdownBlock[] {
  const normalized = source.replace(/\r\n?/g, '\n')
  const rawLines = normalized.split('\n')
  const blocks: MarkdownBlock[] = []
  let i = 0

  while (i < rawLines.length) {
    const line = rawLines[i]!
    if (!line.trim()) {
      i++
      continue
    }

    const heading = line.match(/^(#{1,3})\s+(.+)$/)
    if (heading) {
      blocks.push({
        type: 'heading',
        level: heading[1]!.length as 1 | 2 | 3,
        inlines: parseInlineMarkdown(heading[2]!.trim()),
      })
      i++
      continue
    }

    if (/^\s*[-*•]\s+/.test(line)) {
      const items: InlineToken[][] = []
      while (i < rawLines.length) {
        const match = rawLines[i]!.match(/^\s*[-*•]\s+(.*)$/)
        if (!match) break
        items.push(parseInlineMarkdown(match[1]!))
        i++
      }
      blocks.push({ type: 'ul', items })
      continue
    }

    if (/^\s*\d+[.)]\s+/.test(line)) {
      const items: { marker: string; inlines: InlineToken[] }[] = []
      while (i < rawLines.length) {
        const match = rawLines[i]!.match(/^\s*(\d+[.)])\s+(.*)$/)
        if (!match) break
        items.push({ marker: match[1]!, inlines: parseInlineMarkdown(match[2]!) })
        i++
      }
      blocks.push({ type: 'ol', items })
      continue
    }

    const paragraphLines: InlineToken[][] = []
    while (i < rawLines.length) {
      const current = rawLines[i]!
      if (
        !current.trim() ||
        /^(#{1,3})\s+/.test(current) ||
        /^\s*[-*•]\s+/.test(current) ||
        /^\s*\d+[.)]\s+/.test(current)
      ) {
        break
      }
      paragraphLines.push(parseInlineMarkdown(current))
      i++
    }
    blocks.push({ type: 'paragraph', lines: paragraphLines })
  }

  return blocks
}
