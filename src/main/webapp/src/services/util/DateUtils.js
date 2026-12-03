import CommonUtils from './CommonUtils.js'

const toString = Object.prototype.toString

class DateUtils {
  convertDateTimeFromServer(date) {
    if (date) {
      return new Date(date)
    }
    else {
      return null
    }
  }

  convertLocalDateFromServer(date) {
    if (date) {
      const dateString = date.split('-')
      return new Date(dateString[0], dateString[1] - 1, dateString[2])
    }
    return null
  }

  convertLocalDateToServer(date) {
    if (date) {
      const parseDate = new Date(date)
      const day = parseDate.getDate().toString().length === 1 ? `0${parseDate.getDate()}` : parseDate.getDate()
      const month = (parseDate.getMonth() + 1).toString().length === 1 ? `0${parseDate.getMonth() + 1}` : parseDate.getMonth() + 1
      return `${parseDate.getFullYear()}-${month}-${day}`
    }
    else {
      return null
    }
  }

  convertLocalDateTimeFromServer(date) {
    if (date) {
      const [datePart, timePart = '00:00'] = date.split('T')
      const [year, month, day] = datePart.split('-').map(Number)
      const [hour, minute] = timePart.split(':').map(Number)
      return new Date(year, month - 1, day, hour, minute)
    }
    return null
  }

  convertLocalDateTimeToServer(date) {
    if (date) {
      const parseDate = new Date(date)
      const pad = value => value.toString().padStart(2, '0')
      return `${parseDate.getFullYear()}-${pad(parseDate.getMonth() + 1)}-${pad(parseDate.getDate())}T${pad(parseDate.getHours())}:${pad(parseDate.getMinutes())}`
    }
    return null
  }

  endOfDay(date) {
    if (date) {
      const result = new Date(date)
      result.setHours(23, 59, 0, 0)
      return result
    }
    return null
  }

  nextWholeLocalHour(date) {
    if (date) {
      const result = new Date(date)
      result.setMinutes(0, 0, 0)
      result.setHours(result.getHours() + 1)
      return result
    }
    return null
  }

  addDaysToLocalDate(date, nbDays) {
    if (date && toString.call(date) === '[object Date]' && !Number.isNaN(nbDays) && typeof nbDays === 'number') {
      const tmp = new Date(date.getTime() + nbDays * 24 * 60 * 60 * 1000)
      return new Date(new Date(tmp.getFullYear(), tmp.getMonth(), tmp.getDate()))
    }
    return null
  }

  dateformat() {
    return 'yyyy-MM-dd'
  }

  convertToIntString(date, format, lang) {
    if (date && format && lang) {
      return new Intl.DateTimeFormat(lang, format).format(CommonUtils.isString(date) ? new Date(date) : date)
    }
    else {
      return null
    }
  }

  formatDateToShortIntString(date, lang) {
    if (date && lang) {
      return this.convertToIntString(
        date,
        {
          year: 'numeric',
          month: 'short',
          day: 'numeric',
        },
        lang,
      )
    }
    else {
      return null
    }
  }

  formatDateToLongIntString(date, lang) {
    if (date && lang) {
      return this.convertToIntString(
        date,
        {
          year: 'numeric',
          month: 'long',
          day: 'numeric',
        },
        lang,
      )
    }
    else {
      return null
    }
  }

  formatDateTimeToShortIntString(date, lang) {
    if (date && lang) {
      return this.convertToIntString(
        date,
        {
          year: 'numeric',
          month: 'short',
          day: 'numeric',
          hour: 'numeric',
          minute: 'numeric',
          second: 'numeric',
        },
        lang,
      )
    }
    else {
      return null
    }
  }

  formatDateTimeToLongIntString(date, lang) {
    if (date && lang) {
      return this.convertToIntString(
        date,
        {
          year: 'numeric',
          month: 'long',
          day: 'numeric',
          hour: 'numeric',
          minute: 'numeric',
          second: 'numeric',
        },
        lang,
      )
    }
    else {
      return null
    }
  }

  isValidDate(dateStr) {
    if (dateStr === undefined) {
      return false
    }
    const dateTime = new Date(dateStr)

    if (Number.isNaN(dateTime)) {
      return false
    }
    return true
  }

  getDateDifference(fromDate, toDate) {
    return new Date(toDate) - new Date(fromDate)
  }

  isValidDateRange(fromDate, toDate) {
    if (fromDate === '' || toDate === '') {
      return true
    }
    if (this.isValidDate(fromDate) === false) {
      return false
    }
    if (this.isValidDate(toDate) === true) {
      const days = this.getDateDifference(fromDate, toDate)
      if (days <= 0) {
        return false
      }
    }
    return true
  }

  // normalize string dd/mm/yyyy or yyyy-mm-dd into date
  normalize(str) {
    if (str && !CommonUtils.isDate(str)) {
      let match = str.match(/^(\d{1,2})\/(\d{1,2})\/(\d{4})$/)
      if (match) {
        return new Date(match[3], match[2] - 1, match[1])
      }
      match = str.match(/^(\d{4})-(\d{1,2})-(\d{1,2})$/)
      if (match) {
        return new Date(match[1], match[2] - 1, match[3])
      }
    }
  }

  min(date1, date2) {
    if (!date1) {
      return date2
    }
    if (!date2) {
      return date1
    }
    return this.getDateDifference(date1, date2) > 0 ? date1 : date2
  }
}
export default new DateUtils()
