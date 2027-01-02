<script setup lang="ts">
import { computed } from 'vue'
import { parseMarkdownBlocks, type InlineToken } from './chatMarkdown'

const props = defineProps<{ text: string }>()
const blocks = computed(() => parseMarkdownBlocks(props.text))

function tokenKey(token: InlineToken, index: number) {
  return `${index}-${token.type}`
}
</script>

<template>
  <div class="space-y-2.5 break-words text-sm leading-relaxed text-foreground [overflow-wrap:anywhere]">
    <template v-for="(block, bIndex) in blocks" :key="bIndex">
      <p
        v-if="block.type === 'heading'"
        :class="block.level === 1 ? 'text-base font-bold' : 'font-semibold'"
        class="text-foreground"
      >
        <template v-for="(token, tIndex) in block.inlines" :key="tokenKey(token, tIndex)">
          <strong v-if="token.type === 'bold'" class="font-semibold">{{ token.value }}</strong>
          <em v-else-if="token.type === 'italic'" class="italic">{{ token.value }}</em>
          <code
            v-else-if="token.type === 'code'"
            class="rounded bg-muted px-1 py-0.5 font-mono text-[0.85em]"
            >{{ token.value }}</code
          >
          <template v-else>{{ token.value }}</template>
        </template>
      </p>

      <p v-else-if="block.type === 'paragraph'">
        <template v-for="(line, lIndex) in block.lines" :key="lIndex">
          <br v-if="lIndex > 0" />
          <template v-for="(token, tIndex) in line" :key="tokenKey(token, tIndex)">
            <strong v-if="token.type === 'bold'" class="font-semibold">{{ token.value }}</strong>
            <em v-else-if="token.type === 'italic'" class="italic">{{ token.value }}</em>
            <code
              v-else-if="token.type === 'code'"
              class="rounded bg-muted px-1 py-0.5 font-mono text-[0.85em]"
              >{{ token.value }}</code
            >
            <template v-else>{{ token.value }}</template>
          </template>
        </template>
      </p>

      <ul v-else-if="block.type === 'ul'" class="list-disc space-y-1.5 pl-5">
        <li v-for="(item, iIndex) in block.items" :key="iIndex">
          <template v-for="(token, tIndex) in item" :key="tokenKey(token, tIndex)">
            <strong v-if="token.type === 'bold'" class="font-semibold">{{ token.value }}</strong>
            <em v-else-if="token.type === 'italic'" class="italic">{{ token.value }}</em>
            <code
              v-else-if="token.type === 'code'"
              class="rounded bg-muted px-1 py-0.5 font-mono text-[0.85em]"
              >{{ token.value }}</code
            >
            <template v-else>{{ token.value }}</template>
          </template>
        </li>
      </ul>

      <ol v-else-if="block.type === 'ol'" class="space-y-1.5 pl-0">
        <li v-for="(item, iIndex) in block.items" :key="iIndex" class="flex gap-2">
          <span class="shrink-0 font-semibold text-muted-foreground">{{ item.marker }}</span>
          <span class="min-w-0 flex-1">
            <template v-for="(token, tIndex) in item.inlines" :key="tokenKey(token, tIndex)">
              <strong v-if="token.type === 'bold'" class="font-semibold">{{ token.value }}</strong>
              <em v-else-if="token.type === 'italic'" class="italic">{{ token.value }}</em>
              <code
                v-else-if="token.type === 'code'"
                class="rounded bg-muted px-1 py-0.5 font-mono text-[0.85em]"
                >{{ token.value }}</code
              >
              <template v-else>{{ token.value }}</template>
            </template>
          </span>
        </li>
      </ol>
    </template>
  </div>
</template>
