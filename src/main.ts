import { createApp } from 'vue'
import { createPinia } from 'pinia'

import './assets/app-fixes.css'
import App from './App.vue'
import router from './router'
import { startTableLabels } from './utils/tableLabels'

const app = createApp(App)

app.use(createPinia())
app.use(router)

app.mount('#app')

// phone layout: label each table cell with its column name
startTableLabels()
