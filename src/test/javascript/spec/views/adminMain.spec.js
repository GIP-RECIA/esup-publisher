import { flushPromises, shallowMount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import FetchWrapper from '@/services/util/FetchWrapper.js'
import AdminMain from '@/views/admin/main/AdminMain.vue'

vi.mock('@/services/util/FetchWrapper.js', () => ({
  default: {
    getJson: vi.fn(),
    postJson: vi.fn(),
  },
}))

describe('adminMain.vue tests', () => {
  const schoolHolidays = {
    Lyon: [{ description: 'Winter break', startDate: '2026-02-07', endDate: '2026-02-23' }],
    Paris: [],
  }

  const mountAdminMain = () => shallowMount(AdminMain, {
    global: {
      mocks: {
        $t: param => param,
        $i18n: { locale: 'en-GB' },
      },
    },
  })

  beforeEach(() => {
    vi.clearAllMocks()
    FetchWrapper.getJson.mockResolvedValue({ data: schoolHolidays })
  })

  it('renders the school holiday calendar loaded on mount', async () => {
    const wrapper = mountAdminMain()

    await flushPromises()

    expect(FetchWrapper.getJson).toHaveBeenCalledWith('api/right-to-disconnect/school-holidays')
    expect(wrapper.get('h1').text()).toMatch('admin.main.text')
    expect(wrapper.text()).toContain('Lyon')
    expect(wrapper.text()).toContain('Winter break')
    expect(wrapper.text()).toContain('Paris')
    expect(wrapper.text()).toContain('admin.schoolHolidays.empty')
  })

  it('refreshes and reloads the school holiday calendar', async () => {
    FetchWrapper.postJson.mockResolvedValue({})
    const wrapper = mountAdminMain()

    await flushPromises()
    await wrapper.get('button').trigger('click')
    await flushPromises()

    expect(FetchWrapper.postJson).toHaveBeenCalledWith('api/right-to-disconnect/school-holidays/refresh', {})
    expect(FetchWrapper.getJson).toHaveBeenCalledTimes(2)
    expect(wrapper.text()).toContain('admin.schoolHolidays.success')
    expect(wrapper.get('button').attributes('disabled')).toBeUndefined()
  })
})
