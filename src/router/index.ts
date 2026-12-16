import { createRouter, createWebHistory } from 'vue-router'
import LoginView from '@/views/LoginView.vue'
import DashboardView from '../views/DashboardView.vue'
import MainLayout from '../layout/MainLayout.vue'
import CustomerView from '../views/CustomerView.vue'
import BusView from '../views/BusView.vue'
import DriverView from '../views/DriverView.vue'
import ScheduleView from '../views/ScheduleView.vue'
import BookingView from '../views/BookingView.vue'
import PaymentView from '../views/PaymentView.vue'
import TicketView from '../views/TicketView.vue'
import UserView from '../views/UserView.vue'
import RouteView from '../views/RouteView.vue'
import RouteCreateView from '../views/RouteCreateView.vue'
import RouteDetailView from '../views/RouteDetailView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'login',
      component: LoginView,
    },
    {
      path: '/dashboard',
      component: MainLayout,
      children: [
        {
          path: '',
          name: 'dashboard',
          component: DashboardView,
        },
        {
          path: 'customers',
          name: 'customers',
          component: CustomerView,
        },
        {
          path: 'routes',
          name: 'routes',
          component: RouteView,
        },
        {
          path: 'routes/create',
          name: 'route-create',
          component: RouteCreateView,
        },
        {
          path: 'routes/:scheduleId',
          name: 'route-detail',
          component: RouteDetailView,
        },
        {
          path: 'buses',
          name: 'buses',
          component: BusView,
        },
        {
          path: 'drivers',
          name: 'drivers',
          component: DriverView,
        },
        {
          path: 'schedules',
          name: 'schedules',
          component: ScheduleView,
        },
        {
          path: 'bookings',
          name: 'bookings',
          component: BookingView,
        },
        {
          path: 'payments',
          name: 'payments',
          component: PaymentView,
        },
        {
          path: 'tickets',
          name: 'tickets',
          component: TicketView,
        },
        {
          path: 'users',
          name: 'users',
          component: UserView,
        },
      ],
    },
  ],
})

router.beforeEach((to) => {
  const token = localStorage.getItem('token')

  if (to.path !== '/' && !token) {
    return '/'
  }

  if (to.path === '/' && token) {
    return '/dashboard'
  }
})
export default router
