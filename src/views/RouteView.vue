<script setup lang="ts">
import { API_URL, readApiError } from '@/config/api'
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

type Route = {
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
}

type Driver = {
  driverId: number
  driverName: string
}

type Schedule = {
  scheduleId: number
  route?: Route
  bus?: Bus
  driver?: Driver
  departDate: string
  departTime: string
  arriveTime: string
  price: number
}

type Booking = {
  bookingId: number
  bookingStatus?: string
  schedule?: {
    scheduleId: number
  }
}

const router = useRouter()

const schedules = ref<Schedule[]>([])
const bookings = ref<Booking[]>([])
const buses = ref<Bus[]>([])
const drivers = ref<Driver[]>([])

const search = ref('')
const startDate = ref('')
const endDate = ref('')

const activeTab = ref<'all' | 'upcoming' | 'history'>('all')

const loading = ref(true)
const errorMessage = ref('')
const successMessage = ref('')

/* =========================
   ACTION MENU
========================= */

const activeMenuId = ref<number | null>(null)

const toggleMenu = (scheduleId: number) => {
  activeMenuId.value =
    activeMenuId.value === scheduleId
      ? null
      : scheduleId
}

const closeMenu = () => {
  activeMenuId.value = null
}

/* =========================
   EDIT ROUTE
========================= */

const showRouteEditModal = ref(false)

const routeEditForm = ref<Route>({
  routeId: 0,
  routeOrigin: '',
  routeDestination: '',
  routeDistance: 0,
})

/* =========================
   EDIT SCHEDULE
========================= */

const showScheduleEditModal = ref(false)

const scheduleEditForm = ref({
  scheduleId: 0,
  routeId: 0,
  busId: 0,
  driverId: 0,
  departDate: '',
  departTime: '',
  arriveTime: '',
  price: 0,
})

/* =========================
   DELETE TRIP
========================= */

const showDeleteTripModal = ref(false)
const tripToDelete = ref<Schedule | null>(null)

/* =========================
   AUTH
========================= */

const authHeaders = () => ({
  Authorization:
    `Bearer ${localStorage.getItem('token')}`,
})

/* =========================
   TODAY
========================= */

const today = () => {
  const date = new Date()

  return [
    date.getFullYear(),
    String(date.getMonth() + 1).padStart(2, '0'),
    String(date.getDate()).padStart(2, '0'),
  ].join('-')
}

/* =========================
   BOOKING COUNT
========================= */

const bookingCount = (scheduleId: number) => {
  // cancelled bookings are not tickets
  return bookings.value.filter(
    (booking) =>
      booking.schedule?.scheduleId === scheduleId &&
      booking.bookingStatus !== 'Cancelled',
  ).length
}

/* =========================
   STATUS
========================= */

const scheduleStatus = (schedule: Schedule) => {
  if (schedule.departDate < today()) {
    return 'Completed'
  }

  return 'Scheduled'
}

/* =========================
   FILTER
========================= */

const filteredSchedules = computed(() => {
  const keyword = search.value
    .toLowerCase()
    .trim()

  return schedules.value.filter((schedule) => {
    const routeText =
      `${schedule.route?.routeOrigin ?? ''} ${schedule.route?.routeDestination ?? ''}`.toLowerCase()

    const busText =
      schedule.bus?.busPlateNo
        ?.toLowerCase() ?? ''

    const driverText =
      schedule.driver?.driverName
        ?.toLowerCase() ?? ''

    const matchesSearch =
      routeText.includes(keyword) ||
      busText.includes(keyword) ||
      driverText.includes(keyword) ||
      String(schedule.scheduleId).includes(keyword)

    const matchesStart =
      !startDate.value ||
      schedule.departDate >= startDate.value

    const matchesEnd =
      !endDate.value ||
      schedule.departDate <= endDate.value

    let matchesTab = true

    if (activeTab.value === 'upcoming') {
      matchesTab =
        schedule.departDate >= today()
    }

    if (activeTab.value === 'history') {
      matchesTab =
        schedule.departDate < today()
    }

    return (
      matchesSearch &&
      matchesStart &&
      matchesEnd &&
      matchesTab
    )
  })
})

/* =========================
   LOAD DATA
========================= */

const loadData = async () => {
  loading.value = true
  errorMessage.value = ''

  try {
    const [
      scheduleResponse,
      bookingResponse,
      busResponse,
      driverResponse,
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

      fetch(
        `${API_URL}/api/bus`,
        {
          headers: authHeaders(),
        },
      ),

      fetch(
        `${API_URL}/api/driver`,
        {
          headers: authHeaders(),
        },
      ),
    ])

    if (
      !scheduleResponse.ok ||
      !bookingResponse.ok ||
      !busResponse.ok ||
      !driverResponse.ok
    ) {
      errorMessage.value =
        'Failed to load route information'

      return
    }

    schedules.value =
      await scheduleResponse.json()

    bookings.value =
      await bookingResponse.json()

    buses.value =
      await busResponse.json()

    drivers.value =
      await driverResponse.json()
  } catch {
    errorMessage.value =
      'Cannot connect to server'
  } finally {
    loading.value = false
  }
}

/* =========================
   CREATE
========================= */

const openCreateRoute = () => {
  router.push('/dashboard/routes/create')
}

/* =========================
   VIEW
========================= */

const viewSchedule = (scheduleId: number) => {
  router.push(
    `/dashboard/routes/${scheduleId}`,
  )
}

/* =========================
   EDIT ROUTE
========================= */

const openRouteEdit = (
  schedule: Schedule,
) => {
  closeMenu()

  if (!schedule.route) return

  routeEditForm.value = {
    ...schedule.route,
  }

  showRouteEditModal.value = true
}

const closeRouteEdit = () => {
  showRouteEditModal.value = false
}

const updateRoute = async () => {
  errorMessage.value = ''
  successMessage.value = ''

  try {
    const token =
      localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/route/${routeEditForm.value.routeId}`,
      {
        method: 'PUT',

        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },

        body: JSON.stringify(
          routeEditForm.value,
        ),
      },
    )

    if (!response.ok) {
      errorMessage.value =
        'Failed to update route'

      return
    }

    closeRouteEdit()

    successMessage.value =
      'Route updated successfully'

    await loadData()
  } catch {
    errorMessage.value =
      'Cannot connect to server'
  }
}

/* =========================
   EDIT SCHEDULE
========================= */

const openScheduleEdit = (
  schedule: Schedule,
) => {
  closeMenu()

  scheduleEditForm.value = {
    scheduleId:
    schedule.scheduleId,

    routeId:
      schedule.route?.routeId ?? 0,

    busId:
      schedule.bus?.busId ?? 0,

    driverId:
      schedule.driver?.driverId ?? 0,

    departDate:
    schedule.departDate,

    departTime:
    schedule.departTime,

    arriveTime:
    schedule.arriveTime,

    price:
    schedule.price,
  }

  showScheduleEditModal.value = true
}

const closeScheduleEdit = () => {
  showScheduleEditModal.value = false
}

const updateSchedule = async () => {
  errorMessage.value = ''
  successMessage.value = ''

  try {
    const token =
      localStorage.getItem('token')

    const payload = {
      scheduleId:
      scheduleEditForm.value.scheduleId,

      route: {
        routeId:
        scheduleEditForm.value.routeId,
      },

      bus: {
        busId:
        scheduleEditForm.value.busId,
      },

      driver: {
        driverId:
        scheduleEditForm.value.driverId,
      },

      departDate:
      scheduleEditForm.value.departDate,

      departTime:
      scheduleEditForm.value.departTime,

      arriveTime:
      scheduleEditForm.value.arriveTime,

      price:
      scheduleEditForm.value.price,
    }

    const response = await fetch(
      `${API_URL}/api/schedule/${scheduleEditForm.value.scheduleId}`,
      {
        method: 'PUT',

        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },

        body: JSON.stringify(payload),
      },
    )

    if (!response.ok) {
      errorMessage.value =
        'Failed to update schedule'

      return
    }

    closeScheduleEdit()

    successMessage.value =
      'Schedule updated successfully'

    await loadData()
  } catch {
    errorMessage.value =
      'Cannot connect to server'
  }
}

/* =========================
   DELETE TRIP
========================= */

const requestDeleteTrip = (
  schedule: Schedule,
) => {
  closeMenu()

  tripToDelete.value = schedule
  showDeleteTripModal.value = true
}

const closeDeleteTrip = () => {
  tripToDelete.value = null
  showDeleteTripModal.value = false
}

const deleteTrip = async () => {
  if (!tripToDelete.value) return

  errorMessage.value = ''
  successMessage.value = ''

  try {
    const token =
      localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/schedule/${tripToDelete.value.scheduleId}`,
      {
        method: 'DELETE',

        headers: {
          Authorization: `Bearer ${token}`,
        },
      },
    )

    if (!response.ok) {
      closeDeleteTrip()

      errorMessage.value = await readApiError(
        response,
        'Cannot delete this trip. It may already have bookings.',
      )

      return
    }

    closeDeleteTrip()

    successMessage.value =
      'Scheduled trip deleted successfully'

    await loadData()
  } catch {
    errorMessage.value =
      'Cannot connect to server'
  }
}

onMounted(loadData)
</script>

<template>
  <div class="route-page">

    <!-- HEADER -->

    <div class="page-header">

      <div>
        <h1>Routes</h1>

        <p>
          Manage scheduled routes and trips
        </p>
      </div>

      <button
        class="primary-btn"
        @click="openCreateRoute"
      >
        + Add Route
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
      v-if="errorMessage"
      class="error-message"
    >
      {{ errorMessage }}
    </div>

    <!-- ROUTE CARD -->

    <div class="route-card">

      <!-- TOOLBAR -->

      <div class="toolbar">

        <div class="left-tools">

          <input
            v-model="search"
            class="search"
            type="text"
            placeholder="Search..."
          />

          <input
            v-model="startDate"
            class="date-input"
            type="date"
          />

          <span class="arrow">
            →
          </span>

          <input
            v-model="endDate"
            class="date-input"
            type="date"
          />

        </div>

        <div class="tabs">

          <button
            :class="{
              active:
                activeTab === 'all',
            }"
            @click="activeTab = 'all'"
          >
            All Trips
          </button>

          <button
            :class="{
              active:
                activeTab === 'upcoming',
            }"
            @click="activeTab = 'upcoming'"
          >
            Upcoming
          </button>

          <button
            :class="{
              active:
                activeTab === 'history',
            }"
            @click="activeTab = 'history'"
          >
            History
          </button>

        </div>

      </div>

      <!-- TABLE -->

      <div class="table-wrapper">

        <table>

          <thead>
          <tr>
            <th>Number</th>
            <th>Route</th>
            <th>Departure</th>
            <th>Bus</th>
            <th>Driver</th>
            <th>Tickets</th>
            <th>Seats</th>
            <th>Price</th>
            <th>Status</th>
            <th>Actions</th>
          </tr>
          </thead>

          <tbody>

          <tr
            v-for="schedule in filteredSchedules"
            :key="schedule.scheduleId"
          >

            <td class="number">
              #{{ schedule.scheduleId }}
            </td>

            <td class="route-name">
              {{ schedule.route?.routeOrigin ?? '-' }}
              →
              {{ schedule.route?.routeDestination ?? '-' }}
            </td>

            <td>
              {{ schedule.departDate }}

              <span class="time">
                  {{ schedule.departTime }}
                </span>
            </td>

            <td>
              {{ schedule.bus?.busPlateNo ?? '-' }}
            </td>

            <td>
              {{ schedule.driver?.driverName ?? '-' }}
            </td>

            <td>
              {{ bookingCount(schedule.scheduleId) }}
            </td>

            <td>
              {{ schedule.bus?.busTotalSeat ?? '-' }}
            </td>

            <td class="price">
              ${{ Number(schedule.price).toFixed(2) }}
            </td>

            <td>

                <span
                  class="status"
                  :class="
                    scheduleStatus(schedule)
                      .toLowerCase()
                  "
                >
                  {{ scheduleStatus(schedule) }}
                </span>

            </td>

            <!-- ACTIONS -->

            <td class="action-cell">

              <button
                class="view-btn"
                @click="
                    viewSchedule(schedule.scheduleId)
                  "
              >
                View
              </button>

              <div class="menu-wrapper">

                <button
                  class="menu-btn"
                  @click.stop="
                      toggleMenu(schedule.scheduleId)
                    "
                >
                  ⋮
                </button>

                <div
                  v-if="
                      activeMenuId ===
                      schedule.scheduleId
                    "
                  class="action-menu"
                  @click.stop
                >

                  <button
                    @click="
                        openRouteEdit(schedule)
                      "
                  >
                    Edit Route
                  </button>

                  <button
                    @click="
                        openScheduleEdit(schedule)
                      "
                  >
                    Edit Schedule
                  </button>

                  <button
                    class="danger-menu"
                    @click="
                        requestDeleteTrip(schedule)
                      "
                  >
                    Delete Trip
                  </button>

                </div>

              </div>

            </td>

          </tr>

          <tr
            v-if="
                !loading &&
                filteredSchedules.length === 0
              "
          >
            <td
              colspan="10"
              class="empty"
            >
              No routes found
            </td>
          </tr>

          <tr v-if="loading">
            <td
              colspan="10"
              class="empty"
            >
              Loading routes...
            </td>
          </tr>

          </tbody>

        </table>

      </div>

    </div>

    <!-- =========================
         EDIT ROUTE MODAL
    ========================== -->

    <div
      v-if="showRouteEditModal"
      class="modal-overlay"
      @click.self="closeRouteEdit"
    >

      <div class="modal">

        <div class="modal-header">

          <div>
            <h2>
              Edit Route
            </h2>

            <p>
              Update route information
            </p>
          </div>

          <button
            class="close-btn"
            @click="closeRouteEdit"
          >
            ×
          </button>

        </div>

        <div class="form-grid">

          <div class="form-group">

            <label>
              Route ID
            </label>

            <input
              v-model.number="
                routeEditForm.routeId
              "
              type="number"
              disabled
            />

          </div>

          <div class="form-group">

            <label>
              Distance (km)
            </label>

            <input
              v-model.number="
                routeEditForm.routeDistance
              "
              type="number"
              step="0.1"
            />

          </div>

          <div class="form-group">

            <label>
              Origin
            </label>

            <input
              v-model="
                routeEditForm.routeOrigin
              "
              type="text"
            />

          </div>

          <div class="form-group">

            <label>
              Destination
            </label>

            <input
              v-model="
                routeEditForm.routeDestination
              "
              type="text"
            />

          </div>

        </div>

        <div class="modal-actions">

          <button
            class="secondary-btn"
            @click="closeRouteEdit"
          >
            Cancel
          </button>

          <button
            class="primary-btn"
            @click="updateRoute"
          >
            Save Changes
          </button>

        </div>

      </div>

    </div>

    <!-- =========================
         EDIT SCHEDULE MODAL
    ========================== -->

    <div
      v-if="showScheduleEditModal"
      class="modal-overlay"
      @click.self="closeScheduleEdit"
    >

      <div class="modal">

        <div class="modal-header">

          <div>
            <h2>
              Edit Schedule
            </h2>

            <p>
              Update trip date, time and assignment
            </p>
          </div>

          <button
            class="close-btn"
            @click="closeScheduleEdit"
          >
            ×
          </button>

        </div>

        <div class="form-grid">

          <div class="form-group">

            <label>
              Schedule ID
            </label>

            <input
              v-model.number="
                scheduleEditForm.scheduleId
              "
              type="number"
              disabled
            />

          </div>

          <div class="form-group">

            <label>
              Departure Date
            </label>

            <input
              v-model="
                scheduleEditForm.departDate
              "
              type="date"
            />

          </div>

          <div class="form-group">

            <label>
              Departure Time
            </label>

            <input
              v-model="
                scheduleEditForm.departTime
              "
              type="time"
            />

          </div>

          <div class="form-group">

            <label>
              Arrival Time
            </label>

            <input
              v-model="
                scheduleEditForm.arriveTime
              "
              type="time"
            />

          </div>

          <div class="form-group">

            <label>
              Bus
            </label>

            <select
              v-model.number="
                scheduleEditForm.busId
              "
            >

              <option
                v-for="bus in buses"
                :key="bus.busId"
                :value="bus.busId"
              >
                {{ bus.busPlateNo }}
                -
                {{ bus.busType }}
              </option>

            </select>

          </div>

          <div class="form-group">

            <label>
              Driver
            </label>

            <select
              v-model.number="
                scheduleEditForm.driverId
              "
            >

              <option
                v-for="driver in drivers"
                :key="driver.driverId"
                :value="driver.driverId"
              >
                {{ driver.driverName }}
              </option>

            </select>

          </div>

          <div class="form-group full-width">

            <label>
              Price ($)
            </label>

            <input
              v-model.number="
                scheduleEditForm.price
              "
              type="number"
              min="0"
              step="0.01"
            />

          </div>

        </div>

        <div class="modal-actions">

          <button
            class="secondary-btn"
            @click="closeScheduleEdit"
          >
            Cancel
          </button>

          <button
            class="primary-btn"
            @click="updateSchedule"
          >
            Save Changes
          </button>

        </div>

      </div>

    </div>

    <!-- =========================
         DELETE TRIP MODAL
    ========================== -->

    <div
      v-if="showDeleteTripModal"
      class="modal-overlay"
      @click.self="closeDeleteTrip"
    >

      <div class="delete-modal">

        <div class="delete-icon">
          !
        </div>

        <h2>
          Delete Scheduled Trip?
        </h2>

        <p>
          Are you sure you want to delete trip
          <strong>
            #{{ tripToDelete?.scheduleId }}
          </strong>?
        </p>

        <div class="trip-info">

          {{ tripToDelete?.route?.routeOrigin }}
          →
          {{ tripToDelete?.route?.routeDestination }}

          <br />

          {{ tripToDelete?.departDate }}
          ·
          {{ tripToDelete?.departTime }}

        </div>

        <span class="delete-warning">
          The route itself will not be deleted.
        </span>

        <div class="delete-actions">

          <button
            class="secondary-btn"
            @click="closeDeleteTrip"
          >
            Cancel
          </button>

          <button
            class="danger-btn"
            @click="deleteTrip"
          >
            Delete Trip
          </button>

        </div>

      </div>

    </div>

  </div>
</template>

<style scoped>
.route-page {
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

.primary-btn,
.secondary-btn {
  padding: 9px 15px;
  border-radius: 5px;
  font-size: 12px;
  cursor: pointer;
}

.primary-btn {
  border: none;
  background: #2451eb;
  color: white;
}

.primary-btn:hover {
  background: #173ecb;
}

.secondary-btn {
  border: 1px solid #d6dae4;
  background: white;
  color: #374151;
}

.secondary-btn:hover {
  background: #f6f7f9;
}

/* =========================
   MESSAGES
========================= */

.success-message,
.error-message {
  margin-bottom: 15px;
  padding: 10px 12px;
  border-radius: 5px;
  font-size: 12px;
}

.success-message {
  background: #ecfdf3;
  color: #15803d;
}

.error-message {
  background: #fff1f1;
  color: #dc2626;
}

/* =========================
   ROUTE CARD
========================= */

.route-card {
  position: relative;
  overflow: visible;
  border: 1px solid #e5e7eb;
  background: white;
}

/* =========================
   TOOLBAR
========================= */

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  padding: 13px 15px;
  border-bottom: 1px solid #e5e7eb;
}

.left-tools {
  display: flex;
  align-items: center;
  gap: 8px;
}

.search {
  width: 220px;
}

.search,
.date-input {
  padding: 8px 10px;
  border: 1px solid #d6dae4;
  border-radius: 4px;
  outline: none;
  background: white;
  font-size: 12px;
}

.search:focus,
.date-input:focus {
  border-color: #2451eb;
}

.arrow {
  color: #9ca3af;
}

/* =========================
   TABS
========================= */

.tabs {
  display: flex;
  padding: 3px;
  border-radius: 5px;
  background: #f4f5f7;
}

.tabs button {
  padding: 7px 11px;
  border: none;
  border-radius: 4px;
  background: transparent;
  color: #7b8190;
  font-size: 11px;
  cursor: pointer;
}

.tabs button.active {
  background: white;
  color: #111827;
  box-shadow:
    0 1px 3px rgba(0, 0, 0, 0.08);
}

/* =========================
   TABLE
========================= */

.table-wrapper {
  position: relative;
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

.number {
  color: #6b7280;
}

.route-name {
  color: #111827;
  font-weight: 500;
}

.time {
  margin-left: 5px;
  color: #777f8e;
}

.price {
  color: #111827;
  font-weight: 600;
}

/* =========================
   STATUS
========================= */

.status {
  display: inline-block;
  padding: 4px 8px;
  border: 1px solid #d8dce5;
  border-radius: 4px;
  background: white;
  font-size: 10px;
}

.status.scheduled {
  color: #2451eb;
}

.status.completed {
  background: #f3f4f6;
  color: #6b7280;
}

/* =========================
   ACTIONS
========================= */

.action-cell {
  display: flex;
  align-items: center;
  gap: 5px;
}

.view-btn,
.menu-btn {
  border: 1px solid #d6dae4;
  border-radius: 4px;
  background: white;
  cursor: pointer;
}

.view-btn {
  padding: 5px 9px;
  color: #2451eb;
  font-size: 11px;
}

.view-btn:hover {
  border-color: #2451eb;
  background: #f7f9ff;
}

.menu-btn {
  width: 30px;
  height: 28px;
  color: #374151;
  font-size: 18px;
}

.menu-btn:hover {
  border-color: #2451eb;
  color: #2451eb;
}

.menu-wrapper {
  position: relative;
}

/* OPEN UPWARD */

.action-menu {
  position: absolute;
  right: 0;
  bottom: 34px;
  z-index: 100;

  width: 155px;

  overflow: hidden;

  border: 1px solid #e0e3e9;
  border-radius: 5px;

  background: white;

  box-shadow:
    0 8px 25px rgba(0, 0, 0, 0.15);
}

.action-menu button {
  display: block;
  width: 100%;
  padding: 10px 12px;
  border: none;
  background: white;
  color: #374151;
  text-align: left;
  font-size: 11px;
  cursor: pointer;
}

.action-menu button:hover {
  background: #f7f8fb;
}

.action-menu .danger-menu {
  border-top: 1px solid #edf0f4;
  color: #dc2626;
}

.action-menu .danger-menu:hover {
  background: #fff5f5;
}

/* =========================
   MODAL
========================= */

.modal-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;

  display: flex;
  align-items: center;
  justify-content: center;

  padding: 20px;

  background: rgba(10, 15, 45, 0.48);
}

.modal {
  width: 620px;
  max-width: 100%;
  padding: 25px;
  border-radius: 8px;
  background: white;

  box-shadow:
    0 20px 50px rgba(0, 0, 0, 0.2);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 22px;
}

.modal-header h2 {
  margin: 0;
  color: #111827;
  font-size: 21px;
}

.modal-header p {
  margin: 5px 0 0;
  color: #777f8e;
  font-size: 12px;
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

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-group label {
  color: #374151;
  font-size: 12px;
}

.form-group input,
.form-group select {
  padding: 10px;
  border: 1px solid #d6dae4;
  border-radius: 5px;
  background: white;
  outline: none;
  font-size: 13px;
}

.form-group input:focus,
.form-group select:focus {
  border-color: #2451eb;
}

.form-group input:disabled {
  background: #f3f4f6;
  color: #777f8e;
}

.full-width {
  grid-column: 1 / -1;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 9px;
  margin-top: 24px;
}

/* =========================
   DELETE
========================= */

.delete-modal {
  width: 420px;
  max-width: 100%;
  padding: 30px;
  border-radius: 8px;
  background: white;
  text-align: center;

  box-shadow:
    0 20px 50px rgba(0, 0, 0, 0.2);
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
  color: #111827;
  font-size: 21px;
}

.delete-modal p {
  margin: 0;
  color: #4b5563;
  font-size: 13px;
}

.trip-info {
  margin-top: 10px;
  color: #111827;
  line-height: 1.7;
  font-size: 12px;
  font-weight: 600;
}

.delete-warning {
  display: block;
  margin-top: 9px;
  color: #8a91a0;
  font-size: 11px;
}

.delete-actions {
  display: flex;
  justify-content: center;
  gap: 10px;
  margin-top: 24px;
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
  padding: 40px;
  text-align: center;
  color: #8a91a0;
}

/* =========================
   RESPONSIVE
========================= */

@media (max-width: 1000px) {
  .toolbar {
    flex-direction: column;
    align-items: flex-start;
  }
}

@media (max-width: 700px) {
  .form-grid {
    grid-template-columns: 1fr;
  }

  .full-width {
    grid-column: auto;
  }

  .left-tools {
    flex-wrap: wrap;
  }
}
</style>
