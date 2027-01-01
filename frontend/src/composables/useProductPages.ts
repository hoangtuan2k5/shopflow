import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useInfiniteQuery } from '@tanstack/vue-query'
import { getProducts } from '@/api/catalog'

export interface ProductPageFilters {
  q?: string
  minPrice?: number | null
  maxPrice?: number | null
}

function normalizeFilters(
  input: string | ProductPageFilters,
): { q: string; minPrice: number | null; maxPrice: number | null } {
  if (typeof input === 'string') {
    return { q: input, minPrice: null, maxPrice: null }
  }
  return {
    q: input.q ?? '',
    minPrice: input.minPrice ?? null,
    maxPrice: input.maxPrice ?? null,
  }
}

export function useProductPages(
  filters: MaybeRefOrGetter<string | ProductPageFilters> = '',
) {
  const resolved = computed(() => normalizeFilters(toValue(filters)))
  return useInfiniteQuery({
    queryKey: computed(() => [
      'products',
      'pages',
      resolved.value.q,
      resolved.value.minPrice,
      resolved.value.maxPrice,
    ]),
    queryFn: ({ pageParam, signal }) =>
      getProducts({
        after: pageParam,
        q: resolved.value.q,
        minPrice: resolved.value.minPrice,
        maxPrice: resolved.value.maxPrice,
        signal,
      }),
    initialPageParam: null as string | null,
    getNextPageParam: (page) => page.nextCursor ?? undefined,
    retry: 1,
  })
}
