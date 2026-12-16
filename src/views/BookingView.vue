<script setup lang="ts">
import { API_URL, isAdmin, readApiError } from '@/config/api'
import { computed, onMounted, ref } from 'vue'

const canDelete = isAdmin()

type Customer = {
  customerId: number
  customerName: string
  customerNumberPhone?: string
}

type RouteData = {
  routeId: number
  routeOrigin: string
  routeDestination: string
}

type Bus = {
  busId: number
  busPlateNo: string
  busType: string
  busTotalSeat: number
}

type Schedule = {
  scheduleId: number
  route?: RouteData
  bus?: Bus
  departDate: string
  departTime: string
  arriveTime: string
  price: number
}

type Booking = {
  bookingId: number
  customer?: Customer
  schedule?: Schedule
  bookingSeatNo: string
  bookingStatus: string
}

type BookingForm = {
  bookingId: number
  customerId: number
  scheduleId: number
  bookingSeatNo: string
  bookingStatus: string
}

const bookings = ref<Booking[]>([])
const customers = ref<Customer[]>([])
const schedules = ref<Schedule[]>([])

const search = ref('')
const errorMessage = ref('')
const successMessage = ref('')

const showBookingModal = ref(false)
const isEditing = ref(false)

const showDeleteModal = ref(false)
const bookingToDelete = ref<Booking | null>(null)

const bookingForm = ref<BookingForm>({
  bookingId: 0,
  customerId: 0,
  scheduleId: 0,
  bookingSeatNo: '',
  bookingStatus: 'Pending',
})

/* =========================
   AUTH
========================= */

const authHeaders = () => ({
  Authorization: `Bearer ${localStorage.getItem('token')}`,
})

/* =========================
   SEARCH
========================= */

const filteredBookings = computed(() => {
  const keyword = search.value.toLowerCase().trim()

  return bookings.value.filter((booking) => {
    const customer =
      booking.customer?.customerName?.toLowerCase() ?? ''

    const route =
      `${booking.schedule?.route?.routeOrigin ?? ''} ${
        booking.schedule?.route?.routeDestination ?? ''
      }`.toLowerCase()

    const seat =
      booking.bookingSeatNo?.toLowerCase() ?? ''

    const status =
      booking.bookingStatus?.toLowerCase() ?? ''

    return (
      customer.includes(keyword) ||
      route.includes(keyword) ||
      seat.includes(keyword) ||
      status.includes(keyword) ||
      String(booking.bookingId).includes(keyword)
    )
  })
})

/* =========================
   SELECTED SCHEDULE
========================= */

const selectedSchedule = computed(() => {
  return schedules.value.find(
    (schedule) =>
      schedule.scheduleId === bookingForm.value.scheduleId,
  )
})

/* =========================
   SEATS
========================= */

const totalSeats = computed(() => {
  return selectedSchedule.value?.bus?.busTotalSeat ?? 0
})

const seatNumbers = computed(() => {
  return Array.from(
    { length: totalSeats.value },
    (_, index) => String(index + 1),
  )
})

/*
   For Edit:
   exclude the current booking so its current seat
   is selectable.
*/

const reservedSeatMap = computed(() => {
  const map = new Map<string, Booking>()

  bookings.value.forEach((booking) => {
    if (
      booking.schedule?.scheduleId !==
      bookingForm.value.scheduleId
    ) {
      return
    }

    if (
      isEditing.value &&
      booking.bookingId === bookingForm.value.bookingId
    ) {
      return
    }

    // a cancelled booking frees its seat
    if (booking.bookingStatus === 'Cancelled') {
      return
    }

    map.set(
      String(booking.bookingSeatNo),
      booking,
    )
  })

  return map
})

const isSeatReserved = (seat: string) => {
  return reservedSeatMap.value.has(String(seat))
}

const reservedCount = computed(() => {
  return reservedSeatMap.value.size
})

const availableCount = computed(() => {
  return Math.max(
    totalSeats.value - reservedCount.value,
    0,
  )
})

const selectSeat = (seat: string) => {
  if (isSeatReserved(seat)) {
    return
  }

  bookingForm.value.bookingSeatNo = seat
}

const handleScheduleChange = () => {
  bookingForm.value.bookingSeatNo = ''
}

/* Only trips that have not left yet can be booked.
   When editing, keep the booking's own trip in the list. */
const departureOf = (schedule: Schedule) =>
  new Date(`${String(schedule.departDate).slice(0, 10)}T${schedule.departTime}`)

const bookableSchedules = computed(() => {
  const now = new Date()
  return schedules.value.filter(
    (schedule) =>
      departureOf(schedule) > now ||
      (isEditing.value && schedule.scheduleId === bookingForm.value.scheduleId),
  )
})

/* =========================
   LOAD BOOKINGS
========================= */

const loadBookings = async () => {
  try {
    const response = await fetch(
      `${API_URL}/api/booking`,
      {
        headers: authHeaders(),
      },
    )

    if (!response.ok) {
      errorMessage.value = 'Failed to load bookings'
      return
    }

    bookings.value = await response.json()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

/* =========================
   LOAD CUSTOMERS
========================= */

const loadCustomers = async () => {
  try {
    const response = await fetch(
      `${API_URL}/api/customer`,
      {
        headers: authHeaders(),
      },
    )

    if (!response.ok) {
      errorMessage.value = 'Failed to load customers'
      return
    }

    customers.value = await response.json()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

/* =========================
   LOAD SCHEDULES
========================= */

const loadSchedules = async () => {
  try {
    const response = await fetch(
      `${API_URL}/api/schedule`,
      {
        headers: authHeaders(),
      },
    )

    if (!response.ok) {
      errorMessage.value = 'Failed to load schedules'
      return
    }

    schedules.value = await response.json()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

/* =========================
   ADD BOOKING
========================= */

const openCreateModal = () => {
  errorMessage.value = ''
  successMessage.value = ''

  isEditing.value = false

  bookingForm.value = {
    bookingId: 0,
    customerId: 0,
    scheduleId: 0,
    bookingSeatNo: '',
    bookingStatus: 'Pending',
  }

  showBookingModal.value = true
}

/* =========================
   EDIT BOOKING
========================= */

const openEditModal = (booking: Booking) => {
  errorMessage.value = ''
  successMessage.value = ''

  isEditing.value = true

  bookingForm.value = {
    bookingId: booking.bookingId,
    customerId: booking.customer?.customerId ?? 0,
    scheduleId: booking.schedule?.scheduleId ?? 0,
    bookingSeatNo: String(booking.bookingSeatNo),
    bookingStatus: booking.bookingStatus,
  }

  showBookingModal.value = true
}

const closeBookingModal = () => {
  showBookingModal.value = false
  errorMessage.value = ''
}

/* =========================
   SAVE BOOKING
========================= */

const saveBooking = async () => {
  errorMessage.value = ''
  successMessage.value = ''

  if (bookingForm.value.customerId <= 0) {
    errorMessage.value = 'Please select a customer'
    return
  }

  if (bookingForm.value.scheduleId <= 0) {
    errorMessage.value = 'Please select a schedule'
    return
  }

  if (!bookingForm.value.bookingSeatNo) {
    errorMessage.value = 'Please select a seat'
    return
  }

  if (
    isSeatReserved(
      bookingForm.value.bookingSeatNo,
    )
  ) {
    errorMessage.value =
      'This seat is already reserved'
    return
  }

  try {
    const token = localStorage.getItem('token')

    // No bookingId on create: the database makes it.
    const payload = {
      customer: {
        customerId:
        bookingForm.value.customerId,
      },

      schedule: {
        scheduleId:
        bookingForm.value.scheduleId,
      },

      bookingSeatNo:
      bookingForm.value.bookingSeatNo,

      bookingStatus:
      bookingForm.value.bookingStatus,
    }

    const url = isEditing.value
      ? `${API_URL}/api/booking/${bookingForm.value.bookingId}`
      : `${API_URL}/api/booking`

    const response = await fetch(url, {
      method:
        isEditing.value
          ? 'PUT'
          : 'POST',

      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
      },

      body: JSON.stringify(payload),
    })

    if (!response.ok) {
      errorMessage.value = await readApiError(
        response,
        'Failed to save booking. Check the booking information.',
      )
      return
    }

    closeBookingModal()

    successMessage.value =
      isEditing.value
        ? 'Booking updated successfully'
        : 'Booking created successfully'

    await loadBookings()
  } catch {
    errorMessage.value =
      'Cannot connect to server'
  }
}

/* =========================
   DELETE
========================= */

const requestDeleteBooking = (
  booking: Booking,
) => {
  errorMessage.value = ''

  bookingToDelete.value = booking
  showDeleteModal.value = true
}

const closeDeleteModal = () => {
  bookingToDelete.value = null
  showDeleteModal.value = false
}

const deleteBooking = async () => {
  if (!bookingToDelete.value) return

  errorMessage.value = ''
  successMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/booking/${bookingToDelete.value.bookingId}`,
      {
        method: 'DELETE',

        headers: {
          Authorization: `Bearer ${token}`,
        },
      },
    )

    if (!response.ok) {
      closeDeleteModal()

      errorMessage.value = await readApiError(
        response,
        'Cannot delete this booking. It may already have a payment or ticket.',
      )

      return
    }

    closeDeleteModal()

    successMessage.value =
      'Booking deleted successfully'

    await loadBookings()
  } catch {
    errorMessage.value =
      'Cannot connect to server'
  }
}

/* =========================
   STATUS
========================= */

const statusClass = (status: string) => {
  return status
    ?.toLowerCase()
    .replace(/\s+/g, '-')
}

/* =========================
   START
========================= */

onMounted(async () => {
  await Promise.all([
    loadBookings(),
    loadCustomers(),
    loadSchedules(),
  ])
})
</script>

<template>
  <div class="booking-page">

    <!-- =========================
         HEADER
    ========================== -->

    <div class="page-header">

      <div>
        <h1>Bookings</h1>

        <p>
          Manage passenger bookings and seat reservations
        </p>
      </div>

      <button
        class="primary-btn"
        @click="openCreateModal"
      >
        + Add Booking
      </button>

    </div>

    <!-- MESSAGES -->

    <div
      v-if="successMessage"
      class="success-message"
    >
      {{ successMessage }}
    </div>

    <div
      v-if="errorMessage && !showBookingModal"
      class="error-message"
    >
      {{ errorMessage }}
    </div>

    <!-- =========================
         BOOKING TABLE
    ========================== -->

    <div class="table-card">

      <div class="toolbar">

        <input
          v-model="search"
          type="text"
          placeholder="Search bookings..."
        />

        <span>
          {{ filteredBookings.length }} bookings
        </span>

      </div>

      <div class="table-wrapper">

        <table>

          <thead>
          <tr>
            <th>ID</th>
            <th>Customer</th>
            <th>Route</th>
            <th>Date</th>
            <th>Departure</th>
            <th>Seat</th>
            <th>Status</th>
            <th>Actions</th>
          </tr>
          </thead>

          <tbody>

          <tr
            v-for="booking in filteredBookings"
            :key="booking.bookingId"
          >

            <td>
              #{{ booking.bookingId }}
            </td>

            <td class="customer-name">
              {{
                booking.customer?.customerName
                ?? '-'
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
              {{
                booking.schedule?.departDate
                ?? '-'
              }}
            </td>

            <td>
              {{
                booking.schedule?.departTime
                ?? '-'
              }}
            </td>

            <td>

                <span class="seat-badge">
                  {{ booking.bookingSeatNo }}
                </span>

            </td>

            <td>

                <span
                  class="status-badge"
                  :class="
                    statusClass(
                      booking.bookingStatus,
                    )
                  "
                >
                  {{ booking.bookingStatus }}
                </span>

            </td>

            <td>

              <div class="actions">

                <button
                  class="edit-btn"
                  @click="openEditModal(booking)"
                >
                  Edit
                </button>

                <button
                  v-if="canDelete"
                  class="delete-btn"
                  @click="
                      requestDeleteBooking(booking)
                    "
                >
                  Delete
                </button>

              </div>

            </td>

          </tr>

          <tr
            v-if="filteredBookings.length === 0"
          >

            <td
              colspan="8"
              class="empty"
            >
              No bookings found
            </td>

          </tr>

          </tbody>

        </table>

      </div>

    </div>

    <!-- =========================
         ADD / EDIT BOOKING
    ========================== -->

    <div
      v-if="showBookingModal"
      class="modal-overlay"
      @click.self="closeBookingModal"
    >

      <div class="booking-modal">

        <!-- MODAL HEADER -->

        <div class="modal-header">

          <div>

            <h2>
              {{
                isEditing
                  ? 'Edit Booking'
                  : 'Create Booking'
              }}
            </h2>

            <p>
              Select passenger, trip and seat
            </p>

          </div>

          <button
            class="close-btn"
            @click="closeBookingModal"
          >
            ×
          </button>

        </div>

        <!-- ERROR INSIDE MODAL -->

        <div
          v-if="errorMessage"
          class="error-message"
        >
          {{ errorMessage }}
        </div>

        <!-- BASIC INFORMATION -->

        <div class="booking-form-grid">

          <!-- BOOKING ID: made by the database, only shown when editing -->

          <div v-if="isEditing" class="form-group">

            <label>
              Booking ID
            </label>

            <input
              :value="'#' + bookingForm.bookingId"
              type="text"
              disabled
            />

          </div>

          <!-- CUSTOMER -->

          <div class="form-group">

            <label>
              Customer
            </label>

            <select
              v-model.number="
                bookingForm.customerId
              "
            >

              <option
                :value="0"
                disabled
              >
                Select customer
              </option>

              <option
                v-for="customer in customers"
                :key="customer.customerId"
                :value="customer.customerId"
              >
                #{{ customer.customerId }}
                -
                {{ customer.customerName }}
              </option>

            </select>

          </div>

          <!-- SCHEDULE -->

          <div class="form-group full-width">

            <label>
              Scheduled Trip
            </label>

            <select
              v-model.number="
                bookingForm.scheduleId
              "
              @change="handleScheduleChange"
            >

              <option
                :value="0"
                disabled
              >
                Select scheduled trip
              </option>

              <option
                v-for="schedule in bookableSchedules"
                :key="schedule.scheduleId"
                :value="schedule.scheduleId"
              >

                #{{ schedule.scheduleId }}

                -

                {{
                  schedule.route?.routeOrigin
                  ?? 'Unknown'
                }}

                →

                {{
                  schedule.route?.routeDestination
                  ?? 'Unknown'
                }}

                |

                {{ schedule.departDate }}

                {{ schedule.departTime }}

              </option>

            </select>

          </div>

        </div>

        <!-- =========================
             SELECTED TRIP
        ========================== -->

        <div
          v-if="selectedSchedule"
          class="trip-card"
        >

          <div>

            <span>
              ROUTE
            </span>

            <strong>
              {{
                selectedSchedule.route?.routeOrigin
              }}

              →

              {{
                selectedSchedule.route?.routeDestination
              }}
            </strong>

          </div>

          <div>

            <span>
              DATE
            </span>

            <strong>
              {{ selectedSchedule.departDate }}
            </strong>

          </div>

          <div>

            <span>
              TIME
            </span>

            <strong>
              {{ selectedSchedule.departTime }}
              →
              {{ selectedSchedule.arriveTime }}
            </strong>

          </div>

          <div>

            <span>
              BUS
            </span>

            <strong>
              {{
                selectedSchedule.bus?.busPlateNo
                ?? '-'
              }}
            </strong>

          </div>

          <div>

            <span>
              PRICE
            </span>

            <strong class="trip-price">
              ${{
                Number(
                  selectedSchedule.price,
                ).toFixed(2)
              }}
            </strong>

          </div>

        </div>

        <!-- =========================
             SEAT RESERVATION
        ========================== -->

        <div
          v-if="selectedSchedule"
          class="seat-section"
        >

          <div class="seat-heading">

            <div>

              <h3>
                Select Seat
              </h3>

              <p>
                Click an available seat to reserve it
              </p>

            </div>

            <div class="seat-count">

              <span class="available-count">
                Available:
                <strong>
                  {{ availableCount }}
                </strong>
              </span>

              <span class="reserved-count">
                Reserved:
                <strong>
                  {{ reservedCount }}
                </strong>
              </span>

            </div>

          </div>

          <!-- LEGEND -->

          <div class="legend">

            <div>
              <span class="legend-box available-box"></span>
              Available
            </div>

            <div>
              <span class="legend-box reserved-box"></span>
              Reserved
            </div>

            <div>
              <span class="legend-box selected-box"></span>
              Selected
            </div>

          </div>

          <!-- BUS + INFO -->

          <div class="seat-layout">

            <!-- BUS -->

            <div class="bus">

              <div class="bus-header">

                <strong>
                  BUS
                </strong>

                <span>
                  {{
                    selectedSchedule.bus?.busPlateNo
                  }}
                </span>

              </div>

              <div class="driver-box">
                ◯ Driver
              </div>

              <div class="seat-grid">

                <button
                  v-for="seat in seatNumbers"
                  :key="seat"
                  type="button"
                  class="seat"
                  :class="{
                    reserved:
                      isSeatReserved(seat),

                    available:
                      !isSeatReserved(seat),

                    selected:
                      bookingForm.bookingSeatNo ===
                      seat,
                  }"
                  :disabled="
                    isSeatReserved(seat)
                  "
                  @click="selectSeat(seat)"
                >
                  {{ seat }}
                </button>

              </div>

              <div class="bus-rear">
                REAR
              </div>

            </div>

            <!-- SELECTED SEAT PANEL -->

            <div class="selected-panel">

              <template
                v-if="
                  bookingForm.bookingSeatNo
                "
              >

                <span class="small-label">
                  SELECTED SEAT
                </span>

                <div class="selected-number">
                  {{ bookingForm.bookingSeatNo }}
                </div>

                <div class="selected-status">
                  Available
                </div>

                <div class="selected-info">

                  <div>
                    <span>Route</span>

                    <strong>
                      {{
                        selectedSchedule.route?.routeOrigin
                      }}
                      →
                      {{
                        selectedSchedule.route?.routeDestination
                      }}
                    </strong>
                  </div>

                  <div>
                    <span>Price</span>

                    <strong>
                      ${{
                        Number(
                          selectedSchedule.price,
                        ).toFixed(2)
                      }}
                    </strong>
                  </div>

                </div>

              </template>

              <div
                v-else
                class="no-selection"
              >

                <div class="seat-preview">
                  01
                </div>

                <h4>
                  Select a Seat
                </h4>

                <p>
                  Choose one of the available seats from the bus layout.
                </p>

              </div>

            </div>

          </div>

        </div>

        <!-- NO SCHEDULE -->

        <div
          v-else
          class="choose-trip"
        >
          Select a scheduled trip to view available seats.
        </div>

        <!-- STATUS -->

        <div class="bottom-form">

          <!-- New bookings are always Pending; full payment confirms them.
               When editing, staff may only cancel (or re-open) a booking. -->
          <div v-if="isEditing" class="form-group">

            <label>
              Booking Status
            </label>

            <select
              v-model="
                bookingForm.bookingStatus
              "
            >

              <option value="Pending">
                Pending
              </option>

              <option value="Confirmed" disabled>
                Confirmed (set by payment)
              </option>

              <option value="Cancelled">
                Cancelled
              </option>

            </select>

          </div>

          <div v-else class="form-group">
            <label>
              Booking Status
            </label>
            <input value="Pending (confirmed after full payment)" type="text" disabled />
          </div>

          <div class="selected-seat-field">

            <span>
              Seat Number
            </span>

            <strong>
              {{
                bookingForm.bookingSeatNo
                || 'Not selected'
              }}
            </strong>

          </div>

        </div>

        <!-- FOOTER: error shown again next to the button, so it is always visible -->

        <div
          v-if="errorMessage"
          class="error-message"
        >
          {{ errorMessage }}
        </div>

        <div class="modal-actions">

          <button
            class="cancel-btn"
            @click="closeBookingModal"
          >
            Cancel
          </button>

          <button
            class="primary-btn"
            @click="saveBooking"
          >
            {{
              isEditing
                ? 'Save Changes'
                : 'Create Booking'
            }}
          </button>

        </div>

      </div>

    </div>

    <!-- =========================
         DELETE CONFIRMATION
    ========================== -->

    <div
      v-if="showDeleteModal"
      class="modal-overlay"
      @click.self="closeDeleteModal"
    >

      <div class="delete-modal">

        <div class="delete-icon">
          !
        </div>

        <h2>
          Delete Booking?
        </h2>

        <p>
          Are you sure you want to delete booking
          <strong>
            #{{ bookingToDelete?.bookingId }}
          </strong>?
        </p>

        <div class="delete-info">

          {{
            bookingToDelete?.customer
              ?.customerName
          }}

          ·

          Seat

          {{
            bookingToDelete?.bookingSeatNo
          }}

        </div>

        <span class="delete-warning">
          This action cannot be undone.
        </span>

        <div class="delete-actions">

          <button
            class="cancel-btn"
            @click="closeDeleteModal"
          >
            Cancel
          </button>

          <button
            class="danger-btn"
            @click="deleteBooking"
          >
            Delete Booking
          </button>

        </div>

      </div>

    </div>

  </div>
</template>

<style scoped>
.booking-page {
  width: 100%;
}

/* =========================
   HEADER
========================= */

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;

  margin-bottom: 22px;
}

.page-header h1 {
  margin: 0;

  color: #111827;

  font-size: 27px;
  font-weight: 600;
}

.page-header p {
  margin: 5px 0 0;

  color: #747b89;

  font-size: 13px;
}

/* =========================
   BUTTONS
========================= */

.primary-btn {
  padding: 9px 15px;

  border: none;
  border-radius: 5px;

  background: #2451eb;

  color: white;

  font-size: 12px;

  cursor: pointer;
}

.primary-btn:hover {
  background: #173ecb;
}

.cancel-btn {
  padding: 9px 15px;

  border: 1px solid #d6dae4;
  border-radius: 5px;

  background: white;

  color: #374151;

  font-size: 12px;

  cursor: pointer;
}

/* =========================
   MESSAGES
========================= */

.error-message,
.success-message {
  margin-bottom: 15px;

  padding: 10px 12px;

  border-radius: 5px;

  font-size: 12px;
}

.error-message {
  background: #fff1f1;

  color: #dc2626;
}

.success-message {
  background: #ecfdf3;

  color: #15803d;
}

/* =========================
   TABLE
========================= */

.table-card {
  overflow: hidden;

  border: 1px solid #e5e7eb;

  background: white;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;

  padding: 13px 15px;

  border-bottom: 1px solid #e5e7eb;
}

.toolbar input {
  width: 260px;

  padding: 8px 10px;

  border: 1px solid #d6dae4;
  border-radius: 4px;

  outline: none;

  font-size: 12px;
}

.toolbar span {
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
  padding: 12px 15px;

  background: #f8f9fb;

  color: #555d6c;

  text-align: left;

  white-space: nowrap;

  font-size: 10px;
  font-weight: 600;

  text-transform: uppercase;
}

td {
  padding: 13px 15px;

  border-top: 1px solid #edf0f4;

  color: #374151;

  white-space: nowrap;

  font-size: 12px;
}

tbody tr:hover {
  background: #fafbff;
}

.customer-name {
  color: #111827;

  font-weight: 500;
}

/* =========================
   TABLE SEAT
========================= */

.seat-badge {
  display: inline-block;

  min-width: 30px;

  padding: 4px 8px;

  border-radius: 4px;

  background: #eef2ff;

  color: #2451eb;

  text-align: center;

  font-size: 10px;
  font-weight: 600;
}

/* =========================
   STATUS
========================= */

.status-badge {
  display: inline-block;

  padding: 4px 9px;

  border-radius: 12px;

  background: #eef2ff;

  color: #2451eb;

  font-size: 10px;
}

.status-badge.confirmed {
  background: #ecfdf3;

  color: #15803d;
}

.status-badge.pending {
  background: #fff7e6;

  color: #b56b00;
}

.status-badge.cancelled,
.status-badge.canceled {
  background: #fff1f1;

  color: #dc2626;
}

/* =========================
   ACTIONS
========================= */

.actions {
  display: flex;

  gap: 7px;
}

.edit-btn,
.delete-btn {
  padding: 6px 10px;

  border-radius: 4px;

  font-size: 11px;

  cursor: pointer;
}

.edit-btn {
  border: 1px solid #d6dae4;

  background: white;

  color: #374151;
}

.delete-btn {
  border: 1px solid #ffd8d8;

  background: #fff5f5;

  color: #dc2626;
}

/* =========================
   OVERLAY
========================= */

.modal-overlay {
  position: fixed;

  inset: 0;

  z-index: 1000;

  display: flex;
  justify-content: center;
  align-items: center;

  padding: 20px;

  background: rgba(10, 15, 45, 0.48);
}

/* =========================
   BOOKING MODAL
========================= */

.booking-modal {
  width: 900px;

  max-width: 100%;

  max-height: 92vh;

  overflow-y: auto;

  padding: 25px;

  border-radius: 8px;

  background: white;

  box-shadow:
    0 25px 60px rgba(0, 0, 0, 0.25);
}

.modal-header {
  display: flex;
  justify-content: space-between;

  margin-bottom: 20px;
}

.modal-header h2 {
  margin: 0;

  color: #111827;

  font-size: 21px;
}

.modal-header p {
  margin: 5px 0 0;

  color: #777f8e;

  font-size: 11px;
}

.close-btn {
  border: none;

  background: transparent;

  color: #6b7280;

  font-size: 25px;

  cursor: pointer;
}

/* =========================
   FORM
========================= */

.booking-form-grid {
  display: grid;

  grid-template-columns: 1fr 1fr;

  gap: 16px;

  margin-bottom: 18px;
}

.form-group {
  display: flex;
  flex-direction: column;

  gap: 6px;
}

.form-group label {
  color: #374151;

  font-size: 11px;
}

.form-group input,
.form-group select {
  padding: 10px;

  border: 1px solid #d6dae4;
  border-radius: 5px;

  background: white;

  outline: none;

  font-size: 12px;
}

.form-group input:focus,
.form-group select:focus {
  border-color: #2451eb;
}

.form-group input:disabled {
  background: #f3f4f6;
}

.full-width {
  grid-column: 1 / -1;
}

/* =========================
   TRIP CARD
========================= */

.trip-card {
  display: grid;

  grid-template-columns:
    1.5fr 1fr 1fr 1fr 0.7fr;

  gap: 1px;

  margin-bottom: 20px;

  overflow: hidden;

  border: 1px solid #e5e7eb;
  border-radius: 6px;

  background: #e5e7eb;
}

.trip-card > div {
  display: flex;
  flex-direction: column;

  gap: 5px;

  padding: 12px;

  background: #fafbff;
}

.trip-card span {
  color: #8a91a0;

  font-size: 9px;
}

.trip-card strong {
  color: #111827;

  font-size: 11px;
}

.trip-price {
  color: #15803d !important;
}

/* =========================
   SEAT SECTION
========================= */

.seat-section {
  padding: 18px;

  border: 1px solid #e5e7eb;
  border-radius: 6px;

  background: #fcfdff;
}

.seat-heading {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.seat-heading h3 {
  margin: 0;

  font-size: 14px;
}

.seat-heading p {
  margin: 4px 0 0;

  color: #7b8392;

  font-size: 10px;
}

.seat-count {
  display: flex;

  gap: 15px;

  font-size: 10px;
}

.available-count {
  color: #15803d;
}

.reserved-count {
  color: #dc2626;
}

/* =========================
   LEGEND
========================= */

.legend {
  display: flex;

  gap: 18px;

  margin: 15px 0;

  color: #555d6c;

  font-size: 10px;
}

.legend > div {
  display: flex;
  align-items: center;

  gap: 5px;
}

.legend-box {
  width: 16px;
  height: 16px;

  border-radius: 3px;
}

.available-box {
  border: 1px solid #2451eb;

  background: white;
}

.reserved-box {
  border: 1px solid #ef4444;

  background: #fee2e2;
}

.selected-box {
  border: 1px solid #2451eb;

  background: #2451eb;
}

/* =========================
   LAYOUT
========================= */

.seat-layout {
  display: grid;

  grid-template-columns:
    minmax(430px, 560px)
    minmax(210px, 1fr);

  gap: 22px;

  align-items: start;
}

/* =========================
   BUS
========================= */

.bus {
  padding: 15px;

  border: 2px solid #dfe3ec;
  border-radius: 18px 18px 10px 10px;

  background: white;
}

.bus-header {
  display: flex;
  justify-content: space-between;

  padding: 7px 10px;

  border-bottom: 1px solid #edf0f4;

  color: #777f8e;

  font-size: 9px;
}

.bus-header strong {
  color: #090b67;
}

.driver-box {
  width: 90px;

  margin: 12px 0 16px auto;

  padding: 7px;

  border: 1px solid #e3e5ea;
  border-radius: 5px;

  color: #6b7280;

  text-align: center;

  font-size: 9px;
}

/* =========================
   SEAT GRID
========================= */

.seat-grid {
  display: grid;

  grid-template-columns:
    repeat(2, 40px)
    26px
    repeat(2, 40px);

  justify-content: center;

  gap: 8px;
}

.seat:nth-child(4n + 3) {
  grid-column: 4;
}

.seat:nth-child(4n + 4) {
  grid-column: 5;
}

.seat {
  width: 40px;
  height: 36px;

  border-radius: 4px;

  font-size: 10px;
  font-weight: 600;

  cursor: pointer;
}

.seat.available {
  border: 1px solid #5575ff;

  background: white;

  color: #2451eb;
}

.seat.reserved {
  border: 1px solid #ef4444;

  background: #fee2e2;

  color: #dc2626;

  cursor: not-allowed;
}

.seat.selected {
  border-color: #2451eb;

  background: #2451eb;

  color: white;
}

.bus-rear {
  margin-top: 15px;

  padding-top: 9px;

  border-top: 1px solid #edf0f4;

  color: #a0a6b1;

  text-align: center;

  font-size: 8px;
}

/* =========================
   SELECTED PANEL
========================= */

.selected-panel {
  min-height: 230px;

  padding: 18px;

  border: 1px solid #e5e7eb;
  border-radius: 6px;

  background: white;
}

.small-label {
  color: #8a91a0;

  font-size: 9px;
}

.selected-number {
  margin-top: 3px;

  color: #111827;

  font-size: 28px;
  font-weight: 600;
}

.selected-status {
  display: inline-block;

  margin: 8px 0 15px;

  padding: 4px 9px;

  border-radius: 12px;

  background: #ecfdf3;

  color: #15803d;

  font-size: 9px;
  font-weight: 600;
}

.selected-info > div {
  display: flex;
  justify-content: space-between;

  gap: 10px;

  padding: 8px 0;

  border-bottom: 1px solid #edf0f4;

  font-size: 10px;
}

.selected-info span {
  color: #777f8e;
}

.selected-info strong {
  color: #111827;

  text-align: right;
}

.no-selection {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  min-height: 195px;

  text-align: center;
}

.seat-preview {
  width: 42px;
  height: 37px;

  display: flex;
  align-items: center;
  justify-content: center;

  border: 1px solid #5575ff;
  border-radius: 4px;

  color: #2451eb;

  font-size: 10px;
}

.no-selection h4 {
  margin: 12px 0 0;

  font-size: 12px;
}

.no-selection p {
  max-width: 170px;

  margin: 6px 0 0;

  color: #888f9c;

  line-height: 1.5;

  font-size: 9px;
}

/* =========================
   CHOOSE TRIP
========================= */

.choose-trip {
  padding: 45px;

  border: 1px dashed #d6dae4;
  border-radius: 6px;

  color: #8a91a0;

  text-align: center;

  font-size: 11px;
}

/* =========================
   BOTTOM FORM
========================= */

.bottom-form {
  display: grid;

  grid-template-columns: 1fr 1fr;

  gap: 16px;

  margin-top: 18px;
}

.selected-seat-field {
  display: flex;
  flex-direction: column;

  gap: 6px;

  padding: 10px 12px;

  border: 1px solid #e5e7eb;
  border-radius: 5px;

  background: #fafbff;
}

.selected-seat-field span {
  color: #777f8e;

  font-size: 10px;
}

.selected-seat-field strong {
  color: #2451eb;

  font-size: 13px;
}

/* =========================
   MODAL ACTIONS
========================= */

.modal-actions {
  display: flex;
  justify-content: flex-end;

  gap: 9px;

  margin-top: 20px;
}

/* =========================
   DELETE
========================= */

.delete-modal {
  width: 420px;

  padding: 30px;

  border-radius: 8px;

  background: white;

  text-align: center;
}

.delete-icon {
  width: 46px;
  height: 46px;

  margin: 0 auto 18px;

  display: flex;
  align-items: center;
  justify-content: center;

  border-radius: 50%;

  background: #fff1f1;

  color: #dc2626;

  font-size: 23px;
  font-weight: 700;
}

.delete-modal h2 {
  margin: 0 0 10px;

  font-size: 20px;
}

.delete-modal p {
  margin: 0;

  color: #4b5563;

  font-size: 12px;
}

.delete-info {
  margin-top: 9px;

  color: #111827;

  font-size: 11px;
  font-weight: 600;
}

.delete-warning {
  display: block;

  margin-top: 8px;

  color: #8a91a0;

  font-size: 10px;
}

.delete-actions {
  display: flex;
  justify-content: center;

  gap: 10px;

  margin-top: 23px;
}

.danger-btn {
  padding: 9px 15px;

  border: none;
  border-radius: 5px;

  background: #dc2626;

  color: white;

  font-size: 12px;

  cursor: pointer;
}

.danger-btn:hover {
  background: #b91c1c;
}

.empty {
  padding: 35px;

  text-align: center;

  color: #888f9c;
}

/* =========================
   RESPONSIVE
========================= */

@media (max-width: 900px) {

  .seat-layout {
    grid-template-columns: 1fr;
  }

  .trip-card {
    grid-template-columns:
      1fr 1fr;
  }

}

@media (max-width: 700px) {

  .booking-form-grid,
  .bottom-form {
    grid-template-columns: 1fr;
  }

  .full-width {
    grid-column: auto;
  }

}

@media (max-width: 550px) {

  .seat-grid {
    grid-template-columns:
      repeat(2, 35px)
      18px
      repeat(2, 35px);
  }

  .seat {
    width: 35px;
    height: 33px;
  }

}
</style>
