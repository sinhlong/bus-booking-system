<script setup lang="ts">
import { API_URL } from '@/config/api'
import { onMounted, ref } from 'vue'

type Booking = {
  bookingId: number
  bookingSeatNo: string
  bookingStatus: string

  customer?: {
    customerName: string
  }

  schedule?: {
    route?: {
      routeOrigin: string
      routeDestination: string
    }
  }
}

type Payment = {
  paymentPaidAmount: number
}

const username = localStorage.getItem('username')

const totalCustomers = ref(0)
const totalBookings = ref(0)
const totalBuses = ref(0)
const totalRevenue = ref(0)

const recentBookings = ref<Booking[]>([])

const loading = ref(true)
const errorMessage = ref('')

const loadDashboard = async () => {
  loading.value = true
  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const headers = {
      Authorization: `Bearer ${token}`,
    }

    const [
      customerResponse,
      bookingResponse,
      busResponse,
      paymentResponse,
    ] = await Promise.all([
      fetch(`${API_URL}/api/customer`, { headers }),
      fetch(`${API_URL}/api/booking`, { headers }),
      fetch(`${API_URL}/api/bus`, { headers }),
      fetch(`${API_URL}/api/payment`, { headers }),
    ])

    if (
      !customerResponse.ok ||
      !bookingResponse.ok ||
      !busResponse.ok ||
      !paymentResponse.ok
    ) {
      errorMessage.value = 'Failed to load dashboard data'
      return
    }

    const customers = await customerResponse.json()
    const bookings: Booking[] = await bookingResponse.json()
    const buses = await busResponse.json()
    const payments: Payment[] = await paymentResponse.json()

    totalCustomers.value = customers.length
    totalBookings.value = bookings.length
    totalBuses.value = buses.length

    totalRevenue.value = payments.reduce(
      (total, payment) =>
        total + Number(payment.paymentPaidAmount || 0),
      0,
    )

    recentBookings.value = [...bookings]
      .sort((a, b) => b.bookingId - a.bookingId)
      .slice(0, 5)
  } catch {
    errorMessage.value = 'Cannot connect to server'
  } finally {
    loading.value = false
  }
}

onMounted(loadDashboard)
</script>

<template>
  <div class="dashboard-page">

    <div class="page-header">
      <div>
        <h1>Dashboard</h1>
        <p>
          Welcome back,
          <strong>{{ username }}</strong>
        </p>
      </div>
    </div>

    <p v-if="errorMessage" class="error-message">
      {{ errorMessage }}
    </p>

    <div v-if="loading" class="loading">
      Loading dashboard...
    </div>

    <template v-else>

      <!-- STAT CARDS -->

      <div class="stats-grid">

        <div class="stat-card">
          <div class="stat-icon">
            CU
          </div>

          <div>
            <p>Total Customers</p>
            <h2>{{ totalCustomers }}</h2>
          </div>
        </div>

        <div class="stat-card">
          <div class="stat-icon">
            BK
          </div>

          <div>
            <p>Total Bookings</p>
            <h2>{{ totalBookings }}</h2>
          </div>
        </div>

        <div class="stat-card">
          <div class="stat-icon">
            BS
          </div>

          <div>
            <p>Total Buses</p>
            <h2>{{ totalBuses }}</h2>
          </div>
        </div>

        <div class="stat-card">
          <div class="stat-icon">
            $
          </div>

          <div>
            <p>Total Collected</p>
            <h2>
              ${{ totalRevenue.toFixed(2) }}
            </h2>
          </div>
        </div>

      </div>

      <!-- RECENT BOOKINGS -->

      <section class="recent-card">

        <div class="card-header">
          <div>
            <h2>Recent Bookings</h2>
            <p>Latest booking records</p>
          </div>
        </div>

        <div class="table-wrapper">
          <table>

            <thead>
            <tr>
              <th>Booking ID</th>
              <th>Customer</th>
              <th>Route</th>
              <th>Seat</th>
              <th>Status</th>
            </tr>
            </thead>

            <tbody>

            <tr
              v-for="booking in recentBookings"
              :key="booking.bookingId"
            >

              <td class="booking-id">
                #{{ booking.bookingId }}
              </td>

              <td>
                {{
                  booking.customer?.customerName
                  || 'Unknown'
                }}
              </td>

              <td>
                  <span v-if="booking.schedule?.route">
                    {{
                      booking.schedule.route.routeOrigin
                    }}
                    →
                    {{
                      booking.schedule.route.routeDestination
                    }}
                  </span>

                <span v-else>
                    -
                  </span>
              </td>

              <td>
                {{ booking.bookingSeatNo }}
              </td>

              <td>
                  <span
                    class="status"
                    :class="
                      booking.bookingStatus
                        ?.toLowerCase()
                    "
                  >
                    {{ booking.bookingStatus }}
                  </span>
              </td>

            </tr>

            <tr v-if="recentBookings.length === 0">
              <td colspan="5" class="empty">
                No bookings found
              </td>
            </tr>

            </tbody>

          </table>
        </div>

      </section>

    </template>
  </div>
</template>

<style scoped>
.dashboard-page {
  width: 100%;
}

.page-header {
  margin-bottom: 28px;
}

.page-header h1 {
  margin: 0;
  font-size: 30px;
  font-weight: 600;
  color: #111827;
}

.page-header p {
  margin: 7px 0 0;
  font-size: 14px;
  color: #707889;
}

/* STAT CARDS */

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
  margin-bottom: 30px;
}

.stat-card {
  min-height: 125px;

  display: flex;
  align-items: center;
  gap: 18px;

  padding: 22px;

  border: 1px solid #e6e8ef;
  border-radius: 9px;

  background: white;
}

.stat-icon {
  width: 50px;
  height: 50px;

  display: flex;
  align-items: center;
  justify-content: center;

  border-radius: 8px;

  background: #edf2ff;
  color: #2451eb;

  font-size: 14px;
  font-weight: 700;
}

.stat-card p {
  margin: 0 0 7px;

  color: #747c8d;
  font-size: 13px;
}

.stat-card h2 {
  margin: 0;

  color: #111827;
  font-size: 25px;
  font-weight: 600;
}

/* RECENT BOOKINGS */

.recent-card {
  border: 1px solid #e6e8ef;
  border-radius: 9px;

  background: white;

  overflow: hidden;
}

.card-header {
  padding: 21px 22px;

  border-bottom: 1px solid #e6e8ef;
}

.card-header h2 {
  margin: 0;

  color: #111827;

  font-size: 19px;
  font-weight: 600;
}

.card-header p {
  margin: 5px 0 0;

  color: #7a8291;

  font-size: 13px;
}

.table-wrapper {
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
}

th {
  padding: 14px 20px;

  background: #f8f9fc;

  color: #5b6270;

  text-align: left;

  font-size: 12px;
  font-weight: 600;

  text-transform: uppercase;
}

td {
  padding: 16px 20px;

  border-top: 1px solid #edf0f5;

  color: #333a48;

  font-size: 14px;
}

tbody tr:hover {
  background: #fafbff;
}

.booking-id {
  color: #697386;
}

/* STATUS */

.status {
  display: inline-block;

  padding: 5px 10px;

  border-radius: 14px;

  background: #edf2ff;
  color: #2451eb;

  font-size: 12px;
  font-weight: 500;
}

.status.confirmed {
  background: #ecfdf3;
  color: #16803d;
}

.status.cancelled,
.status.canceled {
  background: #fff1f1;
  color: #dc2626;
}

.status.pending {
  background: #fff7e6;
  color: #b56b00;
}

.empty {
  padding: 40px;
  text-align: center;
  color: #8a91a0;
}

.loading {
  padding: 50px;
  text-align: center;
  color: #737b8b;
}

.error-message {
  margin-bottom: 20px;

  padding: 12px 15px;

  border-radius: 6px;

  background: #fff1f1;
  color: #dc2626;
}

/* RESPONSIVE */

@media (max-width: 1000px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 600px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
