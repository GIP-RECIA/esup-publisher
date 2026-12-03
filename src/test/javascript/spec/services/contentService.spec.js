import { beforeEach, describe, expect, it, vi } from 'vitest'
import ContentService from '@/services/entities/content/ContentService.js'
import FetchWrapper from '@/services/util/FetchWrapper.js'

vi.mock('@/services/util/FetchWrapper.js')

describe('contentService.js tests', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('test 1 ContentService - query', async () => {
    const response = {
      data: [],
      headers: [],
    }
    FetchWrapper.getJson = vi.fn().mockReturnValue(Promise.resolve(response))

    const value = await ContentService.query()
    expect(FetchWrapper.getJson).toHaveBeenCalledTimes(1)
    expect(FetchWrapper.getJson).toHaveBeenCalledWith('api/contents')
    expect(value).toStrictEqual(response)
  })

  it('test 2 ContentService - get', async () => {
    const response = {
      data: {
        item: {
          endDate: '2021-12-01T23:59',
          startDate: '2021-12-02T08:00',
          validatedDate: '2021-12-03',
          createdDate: '2021-12-04',
          lastModifiedDate: '2021-12-05',
          body: '<a href="link/to/file">test</a>',
        },
        linkedFiles: [
          {
            uri: 'link/to/file',
          },
          {
            uri: 'link/to/file2',
          },
        ],
      },
      headers: [],
    }
    FetchWrapper.getJson = vi.fn().mockReturnValue(Promise.resolve(response))

    const id = 1
    const value = await ContentService.get(id)
    expect(FetchWrapper.getJson).toHaveBeenCalledTimes(1)
    expect(FetchWrapper.getJson).toHaveBeenCalledWith(`api/contents/${id}`)
    expect(toString.call(value.data.item.endDate)).toStrictEqual('[object Date]')
    expect(toString.call(value.data.item.startDate)).toStrictEqual('[object Date]')
    expect(value.data.item.endDate).toStrictEqual(new Date(2021, 11, 1, 23, 59))
    expect(value.data.item.startDate).toStrictEqual(new Date(2021, 11, 2, 8))
    expect(toString.call(value.data.item.validatedDate)).toStrictEqual('[object Date]')
    expect(toString.call(value.data.item.createdDate)).toStrictEqual('[object Date]')
    expect(toString.call(value.data.item.lastModifiedDate)).toStrictEqual('[object Date]')
    expect(value.data.item.body).toStrictEqual(`<a href="${process.env.VITE_BACK_BASE_URL}link/to/file">test</a>`)
  })

  it('test 3 ContentService - update', async () => {
    FetchWrapper.putJson = vi.fn().mockReturnValue(Promise.resolve({}))

    const data = {
      item: {
        endDate: new Date(2021, 11, 1, 23, 59),
        startDate: new Date(2021, 11, 2, 8),
        body: `<a href="${process.env.VITE_BACK_BASE_URL}link/to/file">test</a>`,
      },
      linkedFiles: [
        {
          uri: 'link/to/file',
        },
        {
          uri: 'link/to/file2',
        },
      ],
    }
    await ContentService.update(data)
    expect(FetchWrapper.putJson).toHaveBeenCalledTimes(1)
    expect(FetchWrapper.putJson).toHaveBeenCalledWith(
      'api/contents',
      expect.objectContaining({
        item: expect.objectContaining({
          endDate: '2021-12-01T23:59',
          startDate: '2021-12-02T08:00',
          body: '<a href="link/to/file">test</a>',
        }),
      }),
    )
  })

  it('preserves instants with an explicit timezone offset', async () => {
    const response = {
      data: {
        item: {
          endDate: '2024-03-31T23:59',
          startDate: '2024-03-30T08:00',
          validatedDate: '2024-03-31T03:30:00+02:00',
          createdDate: '2024-03-31T01:30:00Z',
          lastModifiedDate: '2024-03-31T01:30:00Z',
        },
        linkedFiles: [],
      },
      headers: [],
    }
    FetchWrapper.getJson = vi.fn().mockReturnValue(Promise.resolve(response))

    const value = await ContentService.get(1)

    expect(value.data.item.validatedDate.toISOString()).toBe('2024-03-31T01:30:00.000Z')
    expect(value.data.item.startDate).toStrictEqual(new Date(2024, 2, 30, 8))
    expect(value.data.item.endDate).toStrictEqual(new Date(2024, 2, 31, 23, 59))
  })

  it('test 4 ContentService - save', async () => {
    FetchWrapper.postJson = vi.fn().mockReturnValue(Promise.resolve({}))

    const data = {
      item: {
        endDate: new Date(2021, 11, 1, 23, 59),
        startDate: new Date(2021, 11, 2, 8),
        body: `<a href="${process.env.VITE_BACK_BASE_URL}link/to/file">test</a>`,
      },
      linkedFiles: [
        {
          uri: 'link/to/file',
        },
        {
          uri: 'link/to/file2',
        },
      ],
    }
    await ContentService.save(data)
    expect(FetchWrapper.postJson).toHaveBeenCalledTimes(1)
    expect(FetchWrapper.postJson).toHaveBeenCalledWith(
      'api/contents',
      expect.objectContaining({
        item: expect.objectContaining({
          endDate: '2021-12-01T23:59',
          startDate: '2021-12-02T08:00',
          body: '<a href="link/to/file">test</a>',
        }),
      }),
    )
  })
})
