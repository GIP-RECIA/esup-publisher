<script>
import EnumDatasService from '@/services/entities/enum/EnumDatasService.js'
import ConfigurationService from '@/services/params/ConfigurationService.js'
import store from '@/store/index.js'
import NavBar from './components/navbar/NavBar.vue'
import Spinner from './components/spinner/Spinner.vue'
import LoginModal from './views/account/login/LoginModal.vue'

export default {
  name: 'App',
  components: {
    NavBar,
    Spinner,
    LoginModal,
  },
  data() {
    return {
      // Variable indiquant le mode sur lequel l'application est lancée
      environment: import.meta.env.MODE,
      // Variable indiquant la version de l'application indiquée dans le pom.xml
      backVersion: import.meta.env.VITE_BACK_VERSION,
      // Variable indiquant si les données d'initalisation ont été chargées
      initData: false,
    }
  },
  computed: {
    // Génère les références css de la page
    getMainClass() {
      return ['esup-publisher', this.getCssEnv(), !this.isIframe() ? 'not-in-iframe' : '']
    },
    cssClass() {
      return this.$router.currentRoute.value.meta.cssClass
    },
    loginModalOpened() {
      return store.getLoginModalOpened
    },
    extendedUportalHeader() {
      return ConfigurationService.confInjectedWebComponents?.find(c => c.name === 'extended-uportal-header')
    },
    extendedUportalFooter() {
      return ConfigurationService.confInjectedWebComponents?.find(c => c.name === 'extended-uportal-footer')
    },
  },
  created() {
    // Ajout du script iframe-resizer si on est dans une iFrame
    const isIframe = this.isIframe()
    if (isIframe) {
      const iframeResizerScript = document.createElement('script')
      iframeResizerScript.setAttribute('src', '/commun/postMessage-resize-iframe-in-parent.js')
      document.head.appendChild(iframeResizerScript)
    }
    Promise.all([ConfigurationService.init(), EnumDatasService.init()]).finally(() => {
      this.initData = true
      if (!isIframe)
        this.injectWebComponents()
    })
  },
  beforeMount() {
    // Initialisation du store et de la langue
    store.initializeStore()
    if (this.$i18n.locale !== store.getLanguage) {
      this.$i18n.locale = store.getLanguage
    }
  },
  methods: {
    // Détermine le style css en fonction de l'adresse hôte utilisée
    getCssEnv() {
      const sn = window.location.host
      switch (sn) {
        case 'www.chercan.fr':
          return 'clg18'
        case 'test-clg18.giprecia.net':
          return 'clg18'
        case 'www.colleges-eureliens.fr':
          return 'clg28'
        case 'test-clg28.giprecia.net':
          return 'clg28'
        case 'e-college.indre.fr':
          return 'clg36'
        case 'test-clg36.giprecia.net':
          return 'clg36'
        case 'www.touraine-eschool.fr':
          return 'clg37'
        case 'test-clg37.giprecia.net':
          return 'clg37'
        case 'ent.colleges41.fr':
          return 'clg41'
        case 'test-clg41.giprecia.net':
          return 'clg41'
        case 'mon-e-college.loiret.fr':
          return 'clg45'
        case 'test-clg45.giprecia.net':
          return 'clg45'
        case 'lycees.netocentre.fr':
          return 'lycees'
        case 'test-lycee.giprecia.net':
          return 'lycees'
        case 'cfa.netocentre.fr':
          return 'cfa'
        case 'test-cfa.giprecia.net':
          return 'cfa'
        default:
          return 'default'
      }
    },
    // Détermine si la fenêtre est une iFrame
    isIframe() {
      try {
        // 2 ways to test if iframe depending on browser compatibility
        return window.self !== window.top || window.location !== window.parent.location
      }
      // eslint-disable-next-line unused-imports/no-unused-vars
      catch (e) {
        // default use: the app is in iframe
        return true
      }
    },
    async injectWebComponents() {
      const injectedWebComponents = await ConfigurationService.getConfInjectedWebComponents()
      if (!injectedWebComponents)
        return

      injectedWebComponents.forEach(({ data }) => {
        if (document.querySelector(`script[src="${data.componentPath}"]`))
          return
        const script = document.createElement('script')
        script.setAttribute('src', data.componentPath)
        document.head.appendChild(script)
      })
    },
  },
}
</script>

<template>
  <header v-if="!isIframe()">
    <extended-uportal-header v-if="extendedUportalHeader" v-bind="extendedUportalHeader.data.props" />
  </header>
  <div :class="getMainClass">
    <div v-if="environment === 'development'" class="development" />
    <div class="container-navbar">
      <NavBar />
    </div>
    <div class="container-fluid">
      <Spinner />
      <LoginModal :showModal="loginModalOpened" />
      <div v-if="initData" class="card" :class="cssClass">
        <router-view />
      </div>
      <div class="footer">
        <p class="help text-start">
          <a href="/aide/Publisher/indexAidePublisher.html" target="_blank"><span>{{ $t('footer.help') }}</span></a>
        </p>
        <p class="project text-end">
          <router-link to="/home">
            <span>{{ $t('footer.project') }}</span> <span id="footer-back-version"> v{{ backVersion }}</span>
          </router-link>
        </p>
      </div>
    </div>
  </div>
  <footer v-if="!isIframe()">
    <extended-uportal-footer v-if="extendedUportalFooter" v-bind="extendedUportalFooter.data.props" />
  </footer>
</template>
