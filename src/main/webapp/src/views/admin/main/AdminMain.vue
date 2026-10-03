<script>
import FetchWrapper from '@/services/util/FetchWrapper.js'

export default {
  name: 'AdminMain',
  data() {
    return {
      refreshError: false,
      refreshing: false,
      refreshed: false,
      schoolHolidays: {},
      selectedAcademy: '',
    }
  },
  computed: {
    displayedSchoolHolidays() {
      return Object.entries(this.schoolHolidays)
        .filter(([academy]) => !this.selectedAcademy || academy === this.selectedAcademy)
    },
  },
  mounted() {
    this.loadSchoolHolidays()
  },
  methods: {
    loadSchoolHolidays() {
      FetchWrapper.getJson('api/right-to-disconnect/school-holidays')
        .then((response) => {
          this.schoolHolidays = response.data
        })
    },
    refreshSchoolHolidays() {
      this.refreshing = true
      this.refreshError = false
      this.refreshed = false
      FetchWrapper.postJson('api/right-to-disconnect/school-holidays/refresh', {})
        .then(() => {
          this.refreshed = true
          this.loadSchoolHolidays()
        })
        .catch(() => {
          this.refreshError = true
        })
        .finally(() => {
          this.refreshing = false
        })
    },
    formatDate(date) {
      return new Intl.DateTimeFormat(this.$i18n.locale).format(new Date(`${date}T00:00:00`))
    },
  },
}
</script>

<template>
  <div>
    <h1>{{ $t('admin.main.text') }}</h1>
    <section class="card mt-3">
      <div class="card-body">
        <h2 class="h5">
          {{ $t('admin.schoolHolidays.title') }}
        </h2>
        <p>{{ $t('admin.schoolHolidays.description') }}</p>
        <button type="button" class="btn btn-primary" :disabled="refreshing" @click="refreshSchoolHolidays">
          {{ $t('admin.schoolHolidays.refresh') }}
        </button>
        <p v-if="refreshed" class="text-success mt-2 mb-0">
          {{ $t('admin.schoolHolidays.success') }}
        </p>
        <p v-if="refreshError" class="text-danger mt-2 mb-0">
          {{ $t('admin.schoolHolidays.error') }}
        </p>
        <div class="form-group mt-3">
          <label for="schoolHolidayAcademy">{{ $t('admin.schoolHolidays.academy') }}</label>
          <select id="schoolHolidayAcademy" v-model="selectedAcademy" class="form-select">
            <option value="">
              {{ $t('admin.schoolHolidays.allAcademies') }}
            </option>
            <option v-for="academy in Object.keys(schoolHolidays)" :key="academy" :value="academy">
              {{ academy }}
            </option>
          </select>
        </div>
        <div v-for="[academy, periods] in displayedSchoolHolidays" :key="academy" class="mt-3">
          <h3 class="h6">
            {{ academy }}
          </h3>
          <ul v-if="periods.length" class="mb-0">
            <li v-for="period in periods" :key="`${period.description}-${period.startDate}`">
              {{ period.description }} : {{ formatDate(period.startDate) }} - {{ formatDate(period.endDate) }}
            </li>
          </ul>
          <p v-else class="mb-0">
            {{ $t('admin.schoolHolidays.empty') }}
          </p>
        </div>
      </div>
    </section>
  </div>
</template>
