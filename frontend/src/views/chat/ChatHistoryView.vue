<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { useI18n } from 'vue-i18n'
import {
  IconAlertCircle,
  IconDownload,
  IconMessageCircle,
  IconRefresh,
  IconSearch,
} from '@tabler/icons-vue'
import {
  downloadChatHistoryExport,
  getChatConversationDetail,
  getChatConversations,
  type ChatExportFormat,
} from '@/api'
import ChatMarkdown from '@/components/catalog/ChatMarkdown.vue'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'

const { t, locale } = useI18n()
const searchDraft = ref('')
const appliedQuery = ref('')
const selectedId = ref<string | null>(null)
const exporting = ref(false)
const exportError = ref('')

const conversations = useQuery({
  queryKey: computed(() => ['chat-history', appliedQuery.value]),
  queryFn: ({ signal }) => getChatConversations({ q: appliedQuery.value, limit: 50, signal }),
  retry: false,
})

const items = computed(() => conversations.data.value?.items ?? [])

watch(items, (list) => {
  if (!list.length) {
    selectedId.value = null
    return
  }
  if (!selectedId.value || !list.some((item) => item.id === selectedId.value)) {
    selectedId.value = list[0]!.id
  }
})

const detail = useQuery({
  queryKey: computed(() => ['chat-history-detail', selectedId.value]),
  queryFn: ({ signal }) => getChatConversationDetail(selectedId.value!, signal),
  enabled: computed(() => Boolean(selectedId.value)),
  retry: false,
})

function applySearch() {
  appliedQuery.value = searchDraft.value.trim()
}

function clearSearch() {
  searchDraft.value = ''
  appliedQuery.value = ''
}

function formatTime(iso: string) {
  return new Intl.DateTimeFormat(locale.value, {
    dateStyle: 'short',
    timeStyle: 'short',
    timeZone: 'Asia/Ho_Chi_Minh',
  }).format(new Date(iso))
}

function userLabel(displayName: string | null, username: string | null) {
  if (displayName) return username ? `${displayName} (${username})` : displayName
  return username || t('chatHistory.guest')
}

async function handleExport(format: ChatExportFormat, conversationId?: string) {
  if (exporting.value) return
  exporting.value = true
  exportError.value = ''
  try {
    await downloadChatHistoryExport(format, conversationId)
  } catch {
    exportError.value = t('chatHistory.exportError')
  } finally {
    exporting.value = false
  }
}
</script>

<template>
  <section class="grid gap-6">
    <header class="flex flex-wrap items-start justify-between gap-4 border-b border-border pb-6">
      <div class="space-y-1.5">
        <h1 class="text-3xl font-semibold text-primary">{{ t('chatHistory.title') }}</h1>
        <p class="max-w-2xl text-sm text-muted-foreground">{{ t('chatHistory.subtitle') }}</p>
      </div>
      <div class="flex flex-wrap items-center gap-2">
        <Button
          variant="outline"
          size="sm"
          :disabled="exporting"
          @click="handleExport('md')"
        >
          <IconDownload :size="16" aria-hidden="true" />
          {{ t('chatHistory.exportAllMd') }}
        </Button>
        <Button
          variant="outline"
          size="sm"
          :disabled="exporting"
          @click="handleExport('csv')"
        >
          <IconDownload :size="16" aria-hidden="true" />
          {{ t('chatHistory.exportAllCsv') }}
        </Button>
        <Button
          variant="outline"
          size="sm"
          :disabled="exporting"
          @click="handleExport('json')"
        >
          <IconDownload :size="16" aria-hidden="true" />
          {{ t('chatHistory.exportAllJson') }}
        </Button>
        <Button
          variant="outline"
          size="sm"
          :disabled="conversations.isFetching.value"
          @click="conversations.refetch()"
        >
          <IconRefresh :size="16" aria-hidden="true" />
          {{ t('chatHistory.refresh') }}
        </Button>
      </div>
    </header>

    <p
      v-if="exportError"
      role="alert"
      class="flex items-center gap-2 rounded-lg border border-destructive/30 bg-destructive/5 px-4 py-3 text-sm text-destructive"
    >
      <IconAlertCircle :size="18" aria-hidden="true" />
      {{ exportError }}
    </p>

    <form class="flex flex-wrap items-center gap-2" @submit.prevent="applySearch">
      <div class="relative min-w-[220px] flex-1">
        <IconSearch
          :size="16"
          class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted-foreground"
          aria-hidden="true"
        />
        <Input
          v-model="searchDraft"
          class="pl-9"
          :placeholder="t('chatHistory.searchPlaceholder')"
          :aria-label="t('chatHistory.searchLabel')"
        />
      </div>
      <Button type="submit" size="sm">{{ t('chatHistory.searchButton') }}</Button>
      <Button v-if="appliedQuery" type="button" variant="outline" size="sm" @click="clearSearch">
        {{ t('chatHistory.clearSearch') }}
      </Button>
    </form>

    <p v-if="conversations.isPending.value" role="status" class="text-sm text-muted-foreground">
      {{ t('chatHistory.loading') }}
    </p>
    <div
      v-else-if="conversations.isError.value"
      role="alert"
      class="flex items-center justify-between gap-4 rounded-xl border border-destructive/30 bg-destructive/5 p-4 text-sm text-destructive"
    >
      <span>{{ t('chatHistory.loadError') }}</span>
      <Button variant="outline" size="sm" @click="conversations.refetch()">
        {{ t('common.tryAgain') }}
      </Button>
    </div>
    <div
      v-else-if="!items.length"
      class="grid justify-items-center gap-2 rounded-xl border border-dashed border-border bg-card p-10 text-center"
    >
      <IconMessageCircle :size="28" class="text-muted-foreground" aria-hidden="true" />
      <p class="font-medium">{{ t('chatHistory.emptyTitle') }}</p>
      <p class="text-sm text-muted-foreground">{{ t('chatHistory.emptyHint') }}</p>
    </div>

    <div v-else class="grid min-w-0 gap-5 lg:grid-cols-[22rem_minmax(0,1fr)]">
      <div class="grid max-h-[42rem] content-start gap-2 overflow-y-auto pr-1">
        <button
          v-for="item in items"
          :key="item.id"
          type="button"
          class="grid gap-1.5 rounded-xl border p-3.5 text-left transition-colors hover:border-primary/60"
          :class="
            item.id === selectedId
              ? 'border-primary bg-accent/50 shadow-sm'
              : 'border-border bg-card'
          "
          @click="selectedId = item.id"
        >
          <div class="flex items-center justify-between gap-2">
            <span class="truncate text-sm font-semibold text-foreground">
              {{ userLabel(item.displayName, item.username) }}
            </span>
            <span class="shrink-0 text-[11px] text-muted-foreground">
              {{ formatTime(item.updatedAt) }}
            </span>
          </div>
          <p class="line-clamp-2 text-xs font-medium text-foreground/90">
            {{ item.lastQuestion || t('chatHistory.noQuestion') }}
          </p>
          <p class="line-clamp-2 text-xs text-muted-foreground">
            {{ item.lastReplyPreview }}
          </p>
          <div class="flex items-center gap-2 pt-0.5 text-[11px]">
            <span class="rounded bg-muted px-1.5 py-0.5 font-medium text-muted-foreground">
              {{ t('chatHistory.messageCount', { count: item.messageCount }) }}
            </span>
            <span
              v-if="item.hasError"
              class="rounded bg-destructive/10 px-1.5 py-0.5 font-medium text-destructive"
            >
              {{ t('chatHistory.errorBadge') }}
            </span>
          </div>
        </button>
      </div>

      <article class="grid min-w-0 content-start gap-4 rounded-xl border border-border bg-card p-5">
        <p v-if="detail.isPending.value" role="status" class="text-sm text-muted-foreground">
          {{ t('chatHistory.loading') }}
        </p>
        <p v-else-if="detail.isError.value" role="alert" class="text-sm text-destructive">
          {{ t('chatHistory.detailError') }}
        </p>
        <template v-else-if="detail.data.value">
          <div class="flex flex-wrap items-start justify-between gap-3 border-b border-border pb-4">
            <div class="min-w-0 space-y-1">
              <h2 class="truncate text-lg font-semibold text-primary">
                {{ userLabel(detail.data.value.displayName, detail.data.value.username) }}
              </h2>
              <p class="break-all font-mono text-xs text-muted-foreground">
                {{ detail.data.value.id }} · {{ formatTime(detail.data.value.updatedAt) }}
              </p>
            </div>
            <div class="flex flex-wrap gap-2">
              <Button
                variant="outline"
                size="sm"
                :disabled="exporting"
                @click="handleExport('md', detail.data.value.id)"
              >
                <IconDownload :size="15" aria-hidden="true" />
                {{ t('chatHistory.exportOneMd') }}
              </Button>
              <Button
                variant="outline"
                size="sm"
                :disabled="exporting"
                @click="handleExport('json', detail.data.value.id)"
              >
                <IconDownload :size="15" aria-hidden="true" />
                JSON
              </Button>
            </div>
          </div>

          <div class="grid max-h-[36rem] gap-4 overflow-y-auto pr-1">
            <div
              v-for="msg in detail.data.value.messages"
              :key="msg.id"
              class="grid gap-1.5 rounded-xl border p-3.5"
              :class="
                msg.role === 'user'
                  ? 'border-primary/20 bg-primary/5'
                  : msg.status === 'FAILED'
                    ? 'border-destructive/30 bg-destructive/5'
                    : 'border-border bg-muted/20'
              "
            >
              <div class="flex flex-wrap items-center justify-between gap-2 text-[11px]">
                <div class="flex flex-wrap items-center gap-1.5">
                  <span class="font-semibold uppercase tracking-wider text-foreground">
                    {{ msg.role === 'user' ? t('chatHistory.customer') : t('chatHistory.assistant') }}
                  </span>
                  <span
                    class="rounded bg-background px-1.5 py-0.5 font-medium text-muted-foreground"
                  >
                    {{ t(`chatHistory.sources.${msg.replySource}`) }}
                  </span>
                  <span
                    v-if="msg.status === 'FAILED'"
                    class="rounded bg-destructive/15 px-1.5 py-0.5 font-semibold text-destructive"
                  >
                    {{ msg.errorCode || 'ERROR' }}
                  </span>
                </div>
                <span class="text-muted-foreground">{{ formatTime(msg.createdAt) }}</span>
              </div>
              <p
                v-if="msg.role === 'user'"
                class="whitespace-pre-wrap break-words text-sm leading-relaxed"
              >
                {{ msg.content }}
              </p>
              <ChatMarkdown v-else-if="msg.content" :text="msg.content" />
              <p v-else class="text-xs italic text-muted-foreground">
                {{ t('chatHistory.emptyReply') }}
              </p>
              <p v-if="msg.productIds.length" class="text-xs text-muted-foreground">
                {{ t('chatHistory.suggestedIds', { ids: msg.productIds.join(', ') }) }}
              </p>
            </div>
          </div>
        </template>
      </article>
    </div>
  </section>
</template>
