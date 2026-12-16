<script setup lang="ts">
import { API_URL } from '@/config/api'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

type RouteData = {
  routeId: number
  routeOrigin: string
  routeDestination: string
  routeDistance: number
}

type Bus = {
  busId: number
  busPlateNo: string
  busType: string
  busTotalSeat: number
  busStatus: string
}

type Driver = {
  driverId: number
  driverName: string
  driverNumberPhone?: string
  driverLicenseNo?: string
}

type Schedule = {
  scheduleId: number
  route?: RouteData
  bus?: Bus
  driver?: Driver
  departDate: string
  departTime: string
  arriveTime: string
  price: number
}

type Customer = {
  customerId: number
  customerName: string
  customerNumberPhone?: string
}

type Booking = {
  bookingId: number
  customer?: Customer
  schedule?: {
    scheduleId: number
  }
  bookingSeatNo: string
  bookingStatus: string
}

const route = useRoute()
const router = useRouter()

const schedule = ref<Schedule | null>(null)
const bookings = ref<Booking[]>([])

const loading = ref(true)
const errorMessage = ref('')

const scheduleId = Number(
  route.params.scheduleId,
)

const authHeaders = () => {
  const token = localStorage.getItem('token')

  return {
    Authorization: `Bearer ${token}`,
  }
}

const scheduleBookings = computed(() => {
  // cancelled bookings do not hold a seat
  return bookings.value.filter(
    (booking) =>
      booking.schedule?.scheduleId ===
      scheduleId &&
      booking.bookingStatus !== 'Cancelled',
  )
})

const totalSeats = computed(() => {
  return schedule.value?.bus?.busTotalSeat ?? 0
})

const bookedSeats = computed(() => {
  return scheduleBookings.value.length
})

const availableSeats = computed(() => {
  return Math.max(
    totalSeats.value - bookedSeats.value,
    0,
  )
})

const loadData = async () => {
  loading.value = true
  errorMessage.value = ''

  try {
    const [
      scheduleResponse,
      bookingResponse,
    ] = await Promise.all([
      fetch(
        `${API_URL}/api/schedule`,
        {
          headers: authHeaders(),
        },
      ),

      fetch(
        `${API_URL}/api/booking`,
        {
          headers: authHeaders(),
        },
      ),
    ])

    if (
      !scheduleResponse.ok ||
      !bookingResponse.ok
    ) {
      errorMessage.value =
        'Failed to load route details'
      return
    }

    const scheduleData: Schedule[] =
      await scheduleResponse.json()

    bookings.value =
      await bookingResponse.json()

    schedule.value =
      scheduleData.find(
        (item) =>
          item.scheduleId === scheduleId,
      ) ?? null

    if (!schedule.value) {
      errorMessage.value =
        'Schedule not found'
    }
  } catch {
    errorMessage.value =
      'Cannot connect to server'
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.push('/dashboard/routes')
}

onMounted(loadData)
</script>

<template>
  <div class="detail-page">

    <div class="top-row">

      <div class="title-row">

        <button
          class="back-btn"
          @click="goBack"
        >
          ←
        </button>

        <div>

          <h1 v-if="schedule">
            #{{ schedule.scheduleId }}
            /
            {{ schedule.route?.routeOrigin }}
            -
            {{ schedule.route?.routeDestination }}
          </h1>

          <p>
            Route and reservation information
          </p>

        </div>

      </div>

    </div>

    <div
      v-if="errorMessage"
      class="error-message"
    >
      {{ errorMessage }}
    </div>

    <div
      v-if="loading"
      class="loading"
    >
      Loading route details...
    </div>

    <template v-else-if="schedule">

      <!-- SUMMARY -->

      <div class="section">

        <h2>
          General Information
        </h2>

        <div class="summary-grid">

          <!-- ROUTE DETAILS -->

          <div class="summary-box">

            <div class="box-title">
              Route details
            </div>

            <div class="info-row">
              <span>Route ID</span>
              <strong>
                #{{ schedule.route?.routeId }}
              </strong>
            </div>

            <div class="info-row">
              <span>Route</span>

              <strong>
                {{ schedule.route?.routeOrigin }}
                -
                {{ schedule.route?.routeDestination }}
              </strong>
            </div>

            <div class="info-row">
              <span>Distance</span>

              <strong>
                {{ schedule.route?.routeDistance }} km
              </strong>
            </div>

            <div class="info-row">
              <span>Departure</span>

              <strong>
                {{ schedule.departDate }}
                {{ schedule.departTime }}
              </strong>
            </div>

            <div class="info-row">
              <span>Arrival</span>

              <strong>
                {{ schedule.arriveTime }}
              </strong>
            </div>

            <div class="info-row">
              <span>Ticket price</span>

              <strong>
                ${{ Number(schedule.price).toFixed(2) }}
              </strong>
            </div>

          </div>

          <!-- RESERVATION -->

          <div class="summary-box">

            <div class="box-title">
              Reservation
            </div>

            <div class="info-row">
              <span>Total seats</span>
              <strong>{{ totalSeats }}</strong>
            </div>

            <div class="info-row">
              <span>Reserved seats</span>
              <strong class="reserved">
                {{ bookedSeats }}
              </strong>
            </div>

            <div class="info-row">
              <span>Available seats</span>
              <strong class="available">
                {{ availableSeats }}
              </strong>
            </div>

            <div class="reservation-bar">

              <div
                class="reserved-bar"
                :style="{
                  width:
                    totalSeats > 0
                      ? `${(bookedSeats / totalSeats) * 100}%`
                      : '0%',
                }"
              ></div>

            </div>

          </div>

          <!-- ASSIGNMENT -->

          <div class="summary-box">

            <div class="box-title">
              Assignment
            </div>

            <div class="info-row">
              <span>Bus</span>

              <strong>
                {{ schedule.bus?.busPlateNo ?? '-' }}
              </strong>
            </div>

            <div class="info-row">
              <span>Bus type</span>

              <strong>
                {{ schedule.bus?.busType ?? '-' }}
              </strong>
            </div>

            <div class="info-row">
              <span>Bus status</span>

              <strong>
                {{ schedule.bus?.busStatus ?? '-' }}
              </strong>
            </div>

            <div class="info-row">
              <span>Driver</span>

              <strong>
                {{ schedule.driver?.driverName ?? '-' }}
              </strong>
            </div>

            <div class="info-row">
              <span>License</span>

              <strong>
                {{ schedule.driver?.driverLicenseNo ?? '-' }}
              </strong>
            </div>

          </div>

        </div>

      </div>

      <!-- BOOKINGS -->

      <div class="section booking-section">

        <div class="section-heading">

          <div>
            <h2>
              Reservations
            </h2>

            <p>
              Customers booked on this schedule
            </p>
          </div>

          <span class="count">
            {{ scheduleBookings.length }}
            bookings
          </span>

        </div>

        <div class="table-wrapper">

          <table>

            <thead>
            <tr>
              <th>Booking</th>
              <th>Customer</th>
              <th>Phone</th>
              <th>Seat</th>
              <th>Status</th>
            </tr>
            </thead>

            <tbody>

            <tr
              v-for="booking in scheduleBookings"
              :key="booking.bookingId"
            >

              <td>
                #{{ booking.bookingId }}
              </td>

              <td class="customer">
                {{ booking.customer?.customerName ?? '-' }}
              </td>

              <td>
                {{
                  booking.customer?.customerNumberPhone
                  ?? '-'
                }}
              </td>

              <td>
                  <span class="seat">
                    {{ booking.bookingSeatNo }}
                  </span>
              </td>

              <td>

                  <span
                    class="booking-status"
                    :class="
                      booking.bookingStatus?.toLowerCase()
                    "
                  >
                    {{ booking.bookingStatus }}
                  </span>

              </td>

            </tr>

            <tr v-if="scheduleBookings.length === 0">

              <td
                colspan="5"
                class="empty"
              >
                No reservations yet
              </td>

            </tr>

            </tbody>

          </table>

        </div>

      </div>

    </template>

  </div>
</template>

<style scoped>
.detail-page {
  width: 100%;
}

.top-row {
  margin-bottom: 20px;
}

.title-row {
  display: flex;
  align-items: flex-start;

  gap: 12px;
}

.back-btn {
  width: 32px;
  height: 32px;

  border: 1px solid #d6dae4;
  border-radius: 5px;

  background: white;

  color: #374151;

  cursor: pointer;
}

.title-row h1 {
  margin: 0;

  color: #111827;

  font-size: 25px;
  font-weight: 600;
}

.title-row p {
  margin: 5px 0 0;

  color: #747b89;

  font-size: 12px;
}

.section {
  margin-bottom: 20px;

  padding: 20px;

  border: 1px solid #e5e7eb;

  background: white;
}

.section > h2 {
  margin: 0 0 18px;

  font-size: 15px;
  font-weight: 600;
}

.summary-grid {
  display: grid;

  grid-template-columns:
    1.2fr 0.9fr 1fr;

  gap: 20px;
}

.summary-box {
  padding-right: 18px;

  border-right: 1px solid #edf0f4;
}

.summary-box:last-child {
  border-right: none;
}

.box-title {
  margin-bottom: 13px;

  color: #111827;

  font-size: 12px;
  font-weight: 600;
}

.info-row {
  display: flex;
  justify-content: space-between;

  gap: 16px;

  padding: 7px 0;

  font-size: 12px;
}

.info-row span {
  color: #777f8e;
}

.info-row strong {
  color: #111827;

  text-align: right;

  font-weight: 500;
}

.reserved {
  color: #dc2626 !important;
}

.available {
  color: #15803d !important;
}

.reservation-bar {
  height: 6px;

  margin-top: 15px;

  overflow: hidden;

  border-radius: 6px;

  background: #e9edf5;
}

.reserved-bar {
  height: 100%;

  border-radius: 6px;

  background: #2451eb;
}

.booking-section {
  padding: 0;

  overflow: hidden;
}

.section-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;

  padding: 18px 20px;

  border-bottom: 1px solid #e5e7eb;
}

.section-heading h2 {
  margin: 0;

  font-size: 15px;
}

.section-heading p {
  margin: 4px 0 0;

  color: #777f8e;

  font-size: 11px;
}

.count {
  color: #777f8e;

  font-size: 11px;
}

.table-wrapper {
  overflow-x: auto;
}

table {
  width: 100%;

  border-collapse: collapse;
}

th {
  padding: 11px 15px;

  background: #f8f9fb;

  color: #555d6c;

  text-align: left;

  font-size: 10px;

  text-transform: uppercase;
}

td {
  padding: 12px 15px;

  border-top: 1px solid #edf0f4;

  color: #374151;

  font-size: 12px;
}

.customer {
  color: #111827;

  font-weight: 500;
}

.seat {
  display: inline-block;

  padding: 4px 8px;

  border-radius: 4px;

  background: #eef2ff;

  color: #2451eb;

  font-weight: 600;
}

.booking-status {
  padding: 4px 8px;

  border-radius: 12px;

  background: #eef2ff;

  color: #2451eb;

  font-size: 10px;
}

.booking-status.confirmed {
  background: #ecfdf3;

  color: #15803d;
}

.booking-status.pending {
  background: #fff7e6;

  color: #b56b00;
}

.booking-status.cancelled {
  background: #fff1f1;

  color: #dc2626;
}

.error-message {
  padding: 12px;

  background: #fff1f1;

  color: #dc2626;
}

.loading,
.empty {
  padding: 35px;

  text-align: center;

  color: #888f9c;
}

@media (max-width: 900px) {
  .summary-grid {
    grid-template-columns: 1fr;
  }

  .summary-box {
    padding-right: 0;

    border-right: none;

    border-bottom: 1px solid #edf0f4;

    padding-bottom: 15px;
  }
}
</style>
