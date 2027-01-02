import assert from 'node:assert/strict'
import test from 'node:test'
import { parseInlineMarkdown, parseMarkdownBlocks } from '../chatMarkdown.ts'

test('parses bold, italic, and inline code without touching raw HTML', () => {
  const tokens = parseInlineMarkdown(
    '1. **Sự phù hợp**: *êm* với `Core Mini` <img src=x onerror=alert(1)>',
  )
  assert.deepEqual(tokens, [
    { type: 'text', value: '1. ' },
    { type: 'bold', value: 'Sự phù hợp' },
    { type: 'text', value: ': ' },
    { type: 'italic', value: 'êm' },
    { type: 'text', value: ' với ' },
    { type: 'code', value: 'Core Mini' },
    { type: 'text', value: ' <img src=x onerror=alert(1)>' },
  ])
})

test('parses ordered, unordered lists, headings, and paragraphs', () => {
  const blocks = parseMarkdownBlocks(
    [
      '### Gợi ý nhanh',
      '',
      'Đoạn mở đầu.',
      '',
      '1. **Sự phù hợp**: 10 m²',
      '2. **Lý do nên mua**: Êm',
      '',
      '- Gọn nhẹ',
      '- Tiết kiệm điện',
    ].join('\n'),
  )
  assert.equal(blocks[0]!.type, 'heading')
  assert.equal(blocks[1]!.type, 'paragraph')
  assert.equal(blocks[2]!.type, 'ol')
  if (blocks[2]!.type === 'ol') {
    assert.equal(blocks[2]!.items.length, 2)
    assert.equal(blocks[2]!.items[0]!.marker, '1.')
    assert.deepEqual(blocks[2]!.items[0]!.inlines[0], { type: 'bold', value: 'Sự phù hợp' })
  }
  assert.equal(blocks[3]!.type, 'ul')
  if (blocks[3]!.type === 'ul') {
    assert.equal(blocks[3]!.items.length, 2)
  }
})

test('keeps unclosed bold text readable during streaming', () => {
  const tokens = parseInlineMarkdown('Đang stream **Sự phù hợp')
  assert.deepEqual(tokens, [{ type: 'text', value: 'Đang stream **Sự phù hợp' }])
})
