<script setup lang="ts">
import { RouterLink, RouterView, useRouter } from 'vue-router'

const router = useRouter()

const username = localStorage.getItem('username')
const role = localStorage.getItem('role')

const logout = () => {
  localStorage.removeItem('token')
  localStorage.removeItem('username')
  localStorage.removeItem('role')

  router.push('/')
}
</script>

<template>
  <div class="app-layout">

    <!-- TOP NAVIGATION -->
    <header class="top-nav">
      <div class="nav-container">

        <div class="brand">
          <span class="brand-small">BUS</span>
          <span class="brand-name">BOOKING</span>
        </div>

        <nav class="nav-links">

          <RouterLink to="/dashboard">
            Dashboard
          </RouterLink>

          <RouterLink to="/dashboard/customers">
            Customers
          </RouterLink>

          <!-- We will activate these when their pages are created -->
          <RouterLink to="/dashboard/routes">Routes</RouterLink>
          <RouterLink to="/dashboard/schedules">Schedules</RouterLink>
          <RouterLink to="/dashboard/buses">Buses</RouterLink>
          <RouterLink to="/dashboard/drivers">Drivers</RouterLink>
          <RouterLink to="/dashboard/bookings">Bookings</RouterLink>
          <RouterLink to="/dashboard/payments">Payments</RouterLink>
          <RouterLink to="/dashboard/tickets">Tickets</RouterLink>

          <RouterLink
            v-if="role?.toUpperCase() === 'ADMIN'"
            to="/dashboard/users"
          >
            Users
          </RouterLink>

        </nav>

        <div class="account-area">
          <div class="account-info">
            <strong>{{ username }}</strong>
            <span>{{ role }}</span>
          </div>

          <button
            class="logout-button"
            @click="logout"
          >
            Logout
          </button>
        </div>

      </div>
    </header>

    <!-- PAGE CONTENT -->
    <main class="page-background">
      <div class="page-container">
        <RouterView />
      </div>
    </main>

  </div>
</template>

<style scoped>
:global(*) {
  box-sizing: border-box;
}

:global(body) {
  margin: 0;
  font-family:
    Inter,
    Arial,
    Helvetica,
    sans-serif;
  background: #f5f7fb;
  color: #111827;
}

.app-layout {
  min-height: 100vh;
  background: #f5f7fb;
}

/* ============================= */
/* TOP NAVIGATION */
/* ============================= */

.top-nav {
  min-height: 74px;
  background: #090b67;
  color: white;
}

.nav-container {
  width: 100%;
  min-height: 74px;
  padding: 0 42px;

  display: flex;
  align-items: center;
  flex-wrap: wrap;
}

/* ============================= */
/* BRAND */
/* ============================= */

.brand {
  min-width: 180px;
  display: flex;
  flex-direction: column;
  line-height: 1;
}

.brand-small {
  font-size: 10px;
  letter-spacing: 3px;
  color: #bfc8ff;
}

.brand-name {
  margin-top: 4px;
  font-family: Georgia, serif;
  font-size: 23px;
  letter-spacing: 1px;
}

/* ============================= */
/* NAVIGATION */
/* ============================= */

.nav-links {
  display: flex;
  align-items: stretch;
  flex-wrap: wrap;
  margin-left: 25px;
  flex: 1;
  min-width: 0;
}

.nav-links a,
.nav-disabled {
  display: flex;
  align-items: center;

  min-height: 74px;
  padding: 0 17px;

  color: #dbe1ff;
  text-decoration: none;

  font-size: 14px;

  transition:
    background 0.2s,
    color 0.2s;
}

.nav-links a:hover {
  background: #16198a;
  color: white;
}

.nav-links a.router-link-exact-active {
  background: #1c238f;
  color: white;

  border-bottom: 3px solid #5575ff;
}

.nav-disabled {
  opacity: 0.55;
  cursor: default;
}

/* ============================= */
/* ACCOUNT */
/* ============================= */

.account-area {
  display: flex;
  align-items: center;
  gap: 16px;
}

.account-info {
  display: flex;
  flex-direction: column;
  text-align: right;
}

.account-info strong {
  font-size: 14px;
}

.account-info span {
  margin-top: 2px;
  color: #bfc8ff;
  font-size: 11px;
}

.logout-button {
  padding: 8px 13px;

  border: 1px solid rgba(255, 255, 255, 0.35);
  border-radius: 6px;

  background: transparent;
  color: white;

  cursor: pointer;
}

.logout-button:hover {
  background: rgba(255, 255, 255, 0.12);
}

/* ============================= */
/* CONTENT */
/* ============================= */

.page-background {
  min-height: calc(100vh - 74px);
  padding: 34px;
  background: #eef2ff;
}

.page-container {
  max-width: 1450px;
  min-height: calc(100vh - 142px);

  margin: 0 auto;

  padding: 34px;

  background: white;

  border-radius: 10px;

  box-shadow:
    0 2px 10px rgba(0, 0, 0, 0.04);
}

/* ============================= */
/* RESPONSIVE */
/* ============================= */

@media (max-width: 1100px) {
  .nav-links a,
  .nav-disabled {
    padding: 0 9px;
    font-size: 12px;
  }

  .brand {
    min-width: 140px;
  }

  .nav-links a,
  .nav-disabled {
    min-height: 48px;
  }
}

/* Smaller screens: logo + account on the first line, menu on its own line below */
@media (max-width: 1300px) {
  .nav-links {
    order: 3;
    flex: 1 1 100%;
    margin-left: 0;
  }

  .account-area {
    margin-left: auto;
  }
}

@media (max-width: 800px) {
  .nav-container {
    padding: 8px 16px 0;
  }

  .brand {
    min-width: 0;
  }

  .brand-name {
    font-size: 20px;
  }

  /* menu = one row you can swipe sideways */
  .nav-links {
    flex-wrap: nowrap;
    overflow-x: auto;
    -webkit-overflow-scrolling: touch;
    scrollbar-width: none;
    margin: 6px -16px 0;
    padding: 0 8px;
  }

  .nav-links::-webkit-scrollbar {
    display: none;
  }

  .nav-links a,
  .nav-disabled {
    min-height: 44px;
    padding: 0 12px;
    font-size: 14px;
    white-space: nowrap;
    flex-shrink: 0;
  }

  .account-info strong {
    font-size: 13px;
  }

  .logout-button {
    padding: 6px 10px;
  }

  .page-background {
    padding: 12px;
  }

  .page-container {
    padding: 16px 12px;
  }
}
</style>
