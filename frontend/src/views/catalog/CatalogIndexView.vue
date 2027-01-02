<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useMutation, useQuery, useQueryClient } from '@tanstack/vue-query'
import { useI18n } from 'vue-i18n'
import {
  IconAlertCircle,
  IconCheck,
  IconDatabase,
  IconPlayerPlay,
  IconRefresh,
} from '@tabler/icons-vue'
import {
  ApiClientError,
  getCatalogIndexStatus,
  startCatalogIndexRun,
  updateCatalogIndexSchedule,
  type CatalogIndexRunSummary,
} from '@/api'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'

const { t, locale } = useI18n()
const queryClient = useQueryClient()

const intervalInput = ref('')
const thresholdInput = ref('')
const formInitialized = ref(false)
const feedback = ref('')
const actionError = ref('')

const statusQuery = useQuery({
  queryKey: ['catalog-index-status'],
  queryFn: ({ signal }) => getCatalogIndexStatus(signal),
  retry: false,
  refetchInterval: (query) => (query.state.data?.running ? 1500 : false),
})

const status = computed(() => statusQuery.data.value)
const currentRun = computed(() => status.value?.currentRun ?? null)

watch(
  () => status.value?.settings,
  (settings) => {
    if (!settings || formInitialized.value) return
    intervalInput.value = settings.intervalDays === null ? '' : String(settings.intervalDays)
    thresholdInput.value =
      settings.productChangeThreshold === null ? '' : String(settings.productChangeThreshold)
    formInitialized.value = true
  },
  { immediate: true },
)

const intervalPresets = computed(() => [
  { label: t('catalogIndex.disabled'), value: '' },
  { label: t('catalogIndex.everyDays', { count: 1 }), value: '1' },
  { label: t('catalogIndex.everyDays', { count: 2 }), value: '2' },
  { label: t('catalogIndex.everyDays', { count: 3 }), value: '3' },
])

const thresholdPresets = computed(() => [
  { label: t('catalogIndex.disabled'), value: '' },
  { label: t('catalogIndex.everyProducts', { count: 5 }), value: '5' },
  { label: t('catalogIndex.everyProducts', { count: 10 }), value: '10' },
  { label: t('catalogIndex.everyProducts', { count: 20 }), value: '20' },
])

function extractMessage(error: unknown, fallback: string) {
  if (
    error instanceof ApiClientError &&
    typeof error.details === 'object' &&
    error.details &&
    'message' in error.details &&
    typeof error.details.message === 'string'
  ) {
    return error.details.message
  }
  return fallback
}

const saveScheduleMutation = useMutation({
  mutationFn: () => {
    const rawInterval = intervalInput.value.trim()
    const rawThreshold = thresholdInput.value.trim()
    const intervalDays = rawInterval === '' ? null : Number(rawInterval)
    const productChangeThreshold = rawThreshold === '' ? null : Number(rawThreshold)
    if (
      intervalDays !== null &&
      (!Number.isInteger(intervalDays) || intervalDays < 1 || intervalDays > 30)
    ) {
      throw new Error(t('catalogIndex.invalidInterval'))
    }
    if (
      productChangeThreshold !== null &&
      (!Number.isInteger(productChangeThreshold) ||
        productChangeThreshold < 1 ||
        productChangeThreshold > 10000)
    ) {
      throw new Error(t('catalogIndex.invalidThreshold'))
    }
    return updateCatalogIndexSchedule({ intervalDays, productChangeThreshold })
  },
  onSuccess: (updated) => {
    feedback.value = t('catalogIndex.scheduleSaved')
    actionError.value = ''
    queryClient.setQueryData(['catalog-index-status'], updated)
  },
  onError: (error) => {
    feedback.value = ''
    actionError.value =
      error instanceof ApiClientError
        ? extractMessage(error, t('catalogIndex.scheduleError'))
        : error instanceof Error
          ? error.message
          : t('catalogIndex.scheduleError')
  },
})

const runNowMutation = useMutation({
  mutationFn: startCatalogIndexRun,
  onSuccess: async () => {
    feedback.value = t('catalogIndex.runStarted')
    actionError.value = ''
    await queryClient.invalidateQueries({ queryKey: ['catalog-index-status'] })
  },
  onError: (error) => {
    feedback.value = ''
    actionError.value = extractMessage(error, t('catalogIndex.runError'))
  },
})

function progressPercent(run: CatalogIndexRunSummary) {
  if (run.status === 'COMPLETED') return 100
  if (run.totalProducts <= 0) return run.status === 'RUNNING' ? 5 : 0
  return Math.min(100, Math.round((run.processedProducts / run.totalProducts) * 100))
}

function formatTime(iso: string | null) {
  if (!iso) return '—'
  return new Intl.DateTimeFormat(locale.value, {
    dateStyle: 'short',
    timeStyle: 'medium',
    timeZone: 'Asia/Ho_Chi_Minh',
  }).format(new Date(iso))
}

function formatDuration(run: CatalogIndexRunSummary) {
  if (!run.finishedAt) return t('catalogIndex.inProgress')
  const seconds = Math.max(
    0,
    Math.round((Date.parse(run.finishedAt) - Date.parse(run.startedAt)) / 1000),
  )
  return `${seconds}s`
}
</script>

<template>
  <section class="grid gap-6">
    <header class="flex flex-wrap items-start justify-between gap-4 border-b border-border pb-6">
      <div class="space-y-1.5">
        <h1 class="text-3xl font-semibold text-primary">{{ t('catalogIndex.title') }}</h1>
        <p class="max-w-2xl text-sm text-muted-foreground">{{ t('catalogIndex.subtitle') }}</p>
      </div>
      <div class="flex flex-wrap items-center gap-2">
        <Button
          :disabled="status?.running || runNowMutation.isPending.value"
          @click="runNowMutation.mutate()"
        >
          <IconPlayerPlay :size="16" aria-hidden="true" />
          {{ status?.running ? t('catalogIndex.running') : t('catalogIndex.runNow') }}
        </Button>
        <Button
          variant="outline"
          size="sm"
          :disabled="statusQuery.isFetching.value"
          @click="statusQuery.refetch()"
        >
          <IconRefresh :size="16" aria-hidden="true" />
          {{ t('catalogIndex.refresh') }}
        </Button>
      </div>
    </header>

    <p
      v-if="feedback"
      role="status"
      class="flex items-center gap-2 rounded-lg bg-success-muted px-4 py-3 text-sm text-success"
    >
      <IconCheck :size="18" aria-hidden="true" />
      {{ feedback }}
    </p>
    <p
      v-if="actionError"
      role="alert"
      class="flex items-center gap-2 rounded-lg border border-destructive/30 bg-destructive/5 px-4 py-3 text-sm text-destructive"
    >
      <IconAlertCircle :size="18" aria-hidden="true" />
      {{ actionError }}
    </p>

    <p v-if="statusQuery.isPending.value" role="status" class="text-sm text-muted-foreground">
      {{ t('catalogIndex.loading') }}
    </p>
    <div
      v-else-if="statusQuery.isError.value"
      role="alert"
      class="flex items-center justify-between gap-4 rounded-xl border border-destructive/30 bg-destructive/5 p-4 text-sm text-destructive"
    >
      <span>{{ t('catalogIndex.loadError') }}</span>
      <Button variant="outline" size="sm" @click="statusQuery.refetch()">
        {{ t('common.tryAgain') }}
      </Button>
    </div>

    <template v-else-if="status">
      <div class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div class="rounded-xl border border-border bg-card p-4">
          <p class="text-xs font-medium text-muted-foreground">
            {{ t('catalogIndex.cards.activeProducts') }}
          </p>
          <p class="mt-2 text-2xl font-bold text-primary">{{ status.activeProductCount }}</p>
        </div>
        <div class="rounded-xl border border-border bg-card p-4">
          <p class="text-xs font-medium text-muted-foreground">
            {{ t('catalogIndex.cards.pendingChanges') }}
          </p>
          <p
            class="mt-2 text-2xl font-bold"
            :class="status.pendingChanges > 0 ? 'text-amber-600' : 'text-emerald-700'"
          >
            {{ status.pendingChanges }}
          </p>
        </div>
        <div class="rounded-xl border border-border bg-card p-4">
          <p class="text-xs font-medium text-muted-foreground">
            {{ t('catalogIndex.cards.lastIndexed') }}
          </p>
          <p class="mt-2 text-sm font-semibold text-foreground">
            {{ formatTime(status.settings.lastIndexedAt) }}
          </p>
        </div>
        <div class="rounded-xl border border-border bg-card p-4">
          <p class="text-xs font-medium text-muted-foreground">
            {{ t('catalogIndex.cards.nextRun') }}
          </p>
          <p class="mt-2 text-sm font-semibold text-foreground">
            {{ formatTime(status.settings.nextRunAt) }}
          </p>
        </div>
      </div>

      <article
        v-if="currentRun || status.recentRuns.length"
        class="grid gap-3 rounded-xl border border-border bg-card p-5"
      >
        <div class="flex flex-wrap items-center justify-between gap-2">
          <h2 class="flex items-center gap-2 text-lg font-semibold text-primary">
            <IconDatabase :size="18" aria-hidden="true" />
            {{
              status.running ? t('catalogIndex.liveProgress') : t('catalogIndex.latestRunTitle')
            }}
          </h2>
          <span
            v-if="currentRun || status.recentRuns[0]"
            class="rounded-full px-2.5 py-0.5 text-xs font-semibold"
            :class="
              (currentRun ?? status.recentRuns[0]!).status === 'RUNNING'
                ? 'bg-amber-100 text-amber-800'
                : (currentRun ?? status.recentRuns[0]!).status === 'COMPLETED'
                  ? 'bg-emerald-100 text-emerald-800'
                  : 'bg-destructive/15 text-destructive'
            "
          >
            {{ t(`catalogIndex.statuses.${(currentRun ?? status.recentRuns[0]!).status}`) }}
          </span>
        </div>

        <template v-for="run in [currentRun ?? status.recentRuns[0]!]" :key="run.id">
          <div class="h-3 w-full overflow-hidden rounded-full bg-muted">
            <div
              class="h-full rounded-full transition-all duration-300"
              :class="
                run.status === 'FAILED'
                  ? 'bg-destructive'
                  : run.status === 'COMPLETED'
                    ? 'bg-emerald-600'
                    : 'bg-primary'
              "
              :style="{ width: `${progressPercent(run)}%` }"
            />
          </div>
          <div class="flex flex-wrap items-center justify-between gap-2 text-sm">
            <span class="font-medium text-foreground">
              {{
                t('catalogIndex.progressSummary', {
                  processed: run.processedProducts,
                  total: run.totalProducts,
                  percent: progressPercent(run),
                })
              }}
            </span>
            <span class="text-xs text-muted-foreground">
              {{ t(`catalogIndex.steps.${run.currentStep || run.status}`) }}
              <template v-if="run.currentProductName"> · {{ run.currentProductName }}</template>
            </span>
          </div>
          <p v-if="run.status === 'COMPLETED'" class="text-xs text-muted-foreground">
            {{
              t('catalogIndex.completedStats', {
                indexed: run.indexedCount,
                removed: run.removedCount,
                dimensions: run.dimensions,
              })
            }}
          </p>
          <p v-if="run.errorMessage" class="text-sm text-destructive">
            {{ run.errorMessage }}
          </p>
        </template>
      </article>

      <form
        class="grid gap-5 rounded-xl border border-border bg-card p-5"
        @submit.prevent="saveScheduleMutation.mutate()"
      >
        <div class="space-y-1">
          <h2 class="text-lg font-semibold text-primary">
            {{ t('catalogIndex.scheduleTitle') }}
          </h2>
          <p class="text-sm text-muted-foreground">{{ t('catalogIndex.scheduleHint') }}</p>
        </div>

        <div class="grid gap-5 md:grid-cols-2">
          <div class="grid gap-2.5">
            <label class="text-sm font-medium text-foreground" for="index-interval-days">
              {{ t('catalogIndex.intervalLabel') }}
            </label>
            <div class="flex flex-wrap gap-1.5">
              <button
                v-for="preset in intervalPresets"
                :key="preset.label"
                type="button"
                class="rounded-full border px-3 py-1 text-xs font-medium transition-colors"
                :class="
                  intervalInput === preset.value
                    ? 'border-primary bg-primary text-primary-foreground'
                    : 'border-border bg-background hover:border-primary'
                "
                @click="intervalInput = preset.value"
              >
                {{ preset.label }}
              </button>
            </div>
            <Input
              id="index-interval-days"
              v-model="intervalInput"
              type="number"
              min="1"
              max="30"
              :placeholder="t('catalogIndex.intervalPlaceholder')"
            />
          </div>

          <div class="grid gap-2.5">
            <label class="text-sm font-medium text-foreground" for="index-change-threshold">
              {{ t('catalogIndex.thresholdLabel') }}
            </label>
            <div class="flex flex-wrap gap-1.5">
              <button
                v-for="preset in thresholdPresets"
                :key="preset.label"
                type="button"
                class="rounded-full border px-3 py-1 text-xs font-medium transition-colors"
                :class="
                  thresholdInput === preset.value
                    ? 'border-primary bg-primary text-primary-foreground'
                    : 'border-border bg-background hover:border-primary'
                "
                @click="thresholdInput = preset.value"
              >
                {{ preset.label }}
              </button>
            </div>
            <Input
              id="index-change-threshold"
              v-model="thresholdInput"
              type="number"
              min="1"
              max="10000"
              :placeholder="t('catalogIndex.thresholdPlaceholder')"
            />
          </div>
        </div>

        <div class="flex justify-end">
          <Button type="submit" :disabled="saveScheduleMutation.isPending.value">
            {{
              saveScheduleMutation.isPending.value
                ? t('catalogIndex.saving')
                : t('catalogIndex.saveSchedule')
            }}
          </Button>
        </div>
      </form>

      <article class="grid gap-3 rounded-xl border border-border bg-card p-5">
        <h2 class="text-lg font-semibold text-primary">{{ t('catalogIndex.historyTitle') }}</h2>
        <p v-if="!status.recentRuns.length" class="text-sm text-muted-foreground">
          {{ t('catalogIndex.noRuns') }}
        </p>
        <div v-else class="overflow-x-auto">
          <table class="w-full min-w-[640px] text-left text-sm">
            <thead>
              <tr class="border-b border-border text-xs uppercase text-muted-foreground">
                <th class="pb-2 pr-3 font-medium">#</th>
                <th class="pb-2 pr-3 font-medium">{{ t('catalogIndex.columns.trigger') }}</th>
                <th class="pb-2 pr-3 font-medium">{{ t('catalogIndex.columns.status') }}</th>
                <th class="pb-2 pr-3 font-medium">{{ t('catalogIndex.columns.progress') }}</th>
                <th class="pb-2 pr-3 font-medium">{{ t('catalogIndex.columns.result') }}</th>
                <th class="pb-2 pr-3 font-medium">{{ t('catalogIndex.columns.startedAt') }}</th>
                <th class="pb-2 font-medium">{{ t('catalogIndex.columns.duration') }}</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-border/60">
              <tr v-for="run in status.recentRuns" :key="run.id">
                <td class="py-2.5 pr-3 font-mono text-xs text-muted-foreground">{{ run.id }}</td>
                <td class="py-2.5 pr-3">{{ t(`catalogIndex.triggers.${run.triggerType}`) }}</td>
                <td class="py-2.5 pr-3">
                  <span
                    class="rounded-full px-2 py-0.5 text-xs font-medium"
                    :class="
                      run.status === 'COMPLETED'
                        ? 'bg-emerald-100 text-emerald-800'
                        : run.status === 'RUNNING'
                          ? 'bg-amber-100 text-amber-800'
                          : 'bg-destructive/15 text-destructive'
                    "
                  >
                    {{ t(`catalogIndex.statuses.${run.status}`) }}
                  </span>
                </td>
                <td class="py-2.5 pr-3 text-xs">
                  {{ run.processedProducts }}/{{ run.totalProducts }} ({{ progressPercent(run) }}%)
                </td>
                <td class="py-2.5 pr-3 text-xs text-muted-foreground">
                  <span v-if="run.status === 'COMPLETED'">
                    +{{ run.indexedCount }} / -{{ run.removedCount }}
                  </span>
                  <span v-else-if="run.errorMessage" class="text-destructive">
                    {{ run.errorMessage }}
                  </span>
                  <span v-else>—</span>
                </td>
                <td class="py-2.5 pr-3 text-xs text-muted-foreground">
                  {{ formatTime(run.startedAt) }}
                </td>
                <td class="py-2.5 text-xs text-muted-foreground">{{ formatDuration(run) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </article>
    </template>
  </section>
</template>
