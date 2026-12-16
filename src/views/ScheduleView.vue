<script setup lang="ts">
import { API_URL, isAdmin, readApiError } from '@/config/api'
import { computed, onMounted, ref } from 'vue'

const canDelete = isAdmin()

type Route = {
  routeId: number
  routeOrigin: string
  routeDestination: string
}

type Bus = {
  busId: number
  busPlateNo: string
  busType: string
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

type ScheduleForm = {
  scheduleId: number
  routeId: number
  busId: number
  driverId: number
  departDate: string
  departTime: string
  arriveTime: string
  price: number
}

const schedules = ref<Schedule[]>([])
const routes = ref<Route[]>([])
const buses = ref<Bus[]>([])
const drivers = ref<Driver[]>([])

const search = ref('')
const errorMessage = ref('')

const showModal = ref(false)
const isEditing = ref(false)

const showDeleteModal = ref(false)
const scheduleToDelete = ref<Schedule | null>(null)

const scheduleForm = ref<ScheduleForm>({
  scheduleId: 0,
  routeId: 0,
  busId: 0,
  driverId: 0,
  departDate: '',
  departTime: '',
  arriveTime: '',
  price: 0,
})

const filteredSchedules = computed(() => {
  const keyword = search.value.toLowerCase()

  return schedules.value.filter((schedule) => {
    const route =
      `${schedule.route?.routeOrigin ?? ''} ${schedule.route?.routeDestination ?? ''}`.toLowerCase()

    const bus = schedule.bus?.busPlateNo?.toLowerCase() ?? ''
    const driver = schedule.driver?.driverName?.toLowerCase() ?? ''
    const date = schedule.departDate?.toLowerCase() ?? ''

    return (
      route.includes(keyword) ||
      bus.includes(keyword) ||
      driver.includes(keyword) ||
      date.includes(keyword)
    )
  })
})

const authHeaders = () => {
  const token = localStorage.getItem('token')

  return {
    Authorization: `Bearer ${token}`,
  }
}

const loadSchedules = async () => {
  errorMessage.value = ''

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

const loadRoutes = async () => {
  try {
    const response = await fetch(
      `${API_URL}/api/route`,
      {
        headers: authHeaders(),
      },
    )

    if (response.ok) {
      routes.value = await response.json()
    }
  } catch {
    errorMessage.value = 'Failed to load routes'
  }
}

const loadBuses = async () => {
  try {
    const response = await fetch(
      `${API_URL}/api/bus`,
      {
        headers: authHeaders(),
      },
    )

    if (response.ok) {
      buses.value = await response.json()
    }
  } catch {
    errorMessage.value = 'Failed to load buses'
  }
}

const loadDrivers = async () => {
  try {
    const response = await fetch(
      `${API_URL}/api/driver`,
      {
        headers: authHeaders(),
      },
    )

    if (response.ok) {
      drivers.value = await response.json()
    }
  } catch {
    errorMessage.value = 'Failed to load drivers'
  }
}

const openCreateModal = () => {
  isEditing.value = false

  scheduleForm.value = {
    scheduleId: 0,
    routeId: 0,
    busId: 0,
    driverId: 0,
    departDate: '',
    departTime: '',
    arriveTime: '',
    price: 0,
  }

  showModal.value = true
}

const openEditModal = (schedule: Schedule) => {
  isEditing.value = true

  scheduleForm.value = {
    scheduleId: schedule.scheduleId,
    routeId: schedule.route?.routeId ?? 0,
    busId: schedule.bus?.busId ?? 0,
    driverId: schedule.driver?.driverId ?? 0,
    departDate: schedule.departDate,
    departTime: schedule.departTime,
    arriveTime: schedule.arriveTime,
    price: schedule.price,
  }

  showModal.value = true
}

const closeModal = () => {
  showModal.value = false
}

const saveSchedule = async () => {
  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const payload = {
      scheduleId: isEditing.value ? scheduleForm.value.scheduleId : undefined,

      route: {
        routeId: scheduleForm.value.routeId,
      },

      bus: {
        busId: scheduleForm.value.busId,
      },

      driver: {
        driverId: scheduleForm.value.driverId,
      },

      departDate: scheduleForm.value.departDate,
      departTime: scheduleForm.value.departTime,
      arriveTime: scheduleForm.value.arriveTime,
      price: scheduleForm.value.price,
    }

    const url = isEditing.value
      ? `${API_URL}/api/schedule/${scheduleForm.value.scheduleId}`
      : `${API_URL}/api/schedule`

    const response = await fetch(url, {
      method: isEditing.value ? 'PUT' : 'POST',

      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
      },

      body: JSON.stringify(payload),
    })

    if (!response.ok) {
      errorMessage.value = await readApiError(
        response,
        isEditing.value ? 'Failed to update schedule' : 'Failed to create schedule',
      )

      return
    }

    closeModal()
    await loadSchedules()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

const requestDeleteSchedule = (schedule: Schedule) => {
  scheduleToDelete.value = schedule
  showDeleteModal.value = true
}

const closeDeleteModal = () => {
  showDeleteModal.value = false
  scheduleToDelete.value = null
}

const deleteSchedule = async () => {
  if (!scheduleToDelete.value) return

  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/schedule/${scheduleToDelete.value.scheduleId}`,
      {
        method: 'DELETE',

        headers: {
          Authorization: `Bearer ${token}`,
        },
      },
    )

    if (!response.ok) {
      closeDeleteModal()
      errorMessage.value = await readApiError(response, 'Failed to delete schedule. It may already be used by a booking.')
      return
    }

    closeDeleteModal()
    await loadSchedules()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

onMounted(async () => {
  await Promise.all([
    loadSchedules(),
    loadRoutes(),
    loadBuses(),
    loadDrivers(),
  ])
})
</script>

<template>
  <div class="schedule-page">

    <!-- HEADER -->

    <div class="page-header">

      <div>
        <h1>Schedules</h1>
        <p>Manage bus departure schedules and assignments</p>
      </div>

      <button
        class="primary-btn"
        @click="openCreateModal"
      >
        + Add Schedule
      </button>

    </div>

    <!-- ERROR -->

    <p
      v-if="errorMessage"
      class="error"
    >
      {{ errorMessage }}
    </p>

    <!-- TABLE -->

    <div class="table-card">

      <div class="toolbar">

        <input
          v-model="search"
          type="text"
          placeholder="Search schedules..."
        />

        <span>
          {{ filteredSchedules.length }} schedules
        </span>

      </div>

      <div class="table-wrapper">

        <table>

          <thead>
          <tr>
            <th>ID</th>
            <th>Route</th>
            <th>Bus</th>
            <th>Driver</th>
            <th>Date</th>
            <th>Departure</th>
            <th>Arrival</th>
            <th>Price</th>
            <th>Actions</th>
          </tr>
          </thead>

          <tbody>

          <tr
            v-for="schedule in filteredSchedules"
            :key="schedule.scheduleId"
          >

            <td>
              #{{ schedule.scheduleId }}
            </td>

            <td class="route-name">
              {{ schedule.route?.routeOrigin ?? '-' }}
              →
              {{ schedule.route?.routeDestination ?? '-' }}
            </td>

            <td>
              {{ schedule.bus?.busPlateNo ?? '-' }}
            </td>

            <td>
              {{ schedule.driver?.driverName ?? '-' }}
            </td>

            <td>
              {{ schedule.departDate }}
            </td>

            <td>
              {{ schedule.departTime }}
            </td>

            <td>
              {{ schedule.arriveTime }}
            </td>

            <td class="price">
              ${{ Number(schedule.price).toFixed(2) }}
            </td>

            <td>

              <div class="actions">

                <button
                  class="edit-btn"
                  @click="openEditModal(schedule)"
                >
                  Edit
                </button>

                <button
                  v-if="canDelete"
                  class="delete-btn"
                  @click="requestDeleteSchedule(schedule)"
                >
                  Delete
                </button>

              </div>

            </td>

          </tr>

          <tr v-if="filteredSchedules.length === 0">
            <td
              colspan="9"
              class="empty"
            >
              No schedules found
            </td>
          </tr>

          </tbody>

        </table>

      </div>

    </div>

    <!-- ADD / EDIT MODAL -->

    <div
      v-if="showModal"
      class="modal-overlay"
      @click.self="closeModal"
    >

      <div class="modal">

        <div class="modal-header">

          <div>
            <h2>
              {{ isEditing ? 'Edit Schedule' : 'Add Schedule' }}
            </h2>

            <p>
              {{
                isEditing
                  ? 'Update schedule information'
                  : 'Create a new bus schedule'
              }}
            </p>
          </div>

          <button
            class="close-btn"
            @click="closeModal"
          >
            ×
          </button>

        </div>

        <form @submit.prevent="saveSchedule">

          <div v-if="errorMessage" class="error-message modal-error">
            {{ errorMessage }}
          </div>

          <div class="form-grid">

            <!-- ID -->

            <div v-if="isEditing" class="form-group">

              <label>Schedule ID</label>

              <input
                v-model.number="scheduleForm.scheduleId"
                type="number"
                disabled
              />

            </div>

            <!-- ROUTE -->

            <div class="form-group">

              <label>Route</label>

              <select
                v-model.number="scheduleForm.routeId"
                required
              >

                <option
                  :value="0"
                  disabled
                >
                  Select route
                </option>

                <option
                  v-for="route in routes"
                  :key="route.routeId"
                  :value="route.routeId"
                >
                  {{ route.routeOrigin }}
                  →
                  {{ route.routeDestination }}
                </option>

              </select>

            </div>

            <!-- BUS -->

            <div class="form-group">

              <label>Bus</label>

              <select
                v-model.number="scheduleForm.busId"
                required
              >

                <option
                  :value="0"
                  disabled
                >
                  Select bus
                </option>

                <option
                  v-for="bus in buses"
                  :key="bus.busId"
                  :value="bus.busId"
                >
                  {{ bus.busPlateNo }}
                  - {{ bus.busType }}
                </option>

              </select>

            </div>

            <!-- DRIVER -->

            <div class="form-group">

              <label>Driver</label>

              <select
                v-model.number="scheduleForm.driverId"
                required
              >

                <option
                  :value="0"
                  disabled
                >
                  Select driver
                </option>

                <option
                  v-for="driver in drivers"
                  :key="driver.driverId"
                  :value="driver.driverId"
                >
                  {{ driver.driverName }}
                </option>

              </select>

            </div>

            <!-- DATE -->

            <div class="form-group">

              <label>Departure Date</label>

              <input
                v-model="scheduleForm.departDate"
                type="date"
                required
              />

            </div>

            <!-- PRICE -->

            <div class="form-group">

              <label>Price ($)</label>

              <input
                v-model.number="scheduleForm.price"
                type="number"
                min="0"
                step="0.01"
                required
              />

            </div>

            <!-- DEPART TIME -->

            <div class="form-group">

              <label>Departure Time</label>

              <input
                v-model="scheduleForm.departTime"
                type="time"
                required
              />

            </div>

            <!-- ARRIVE TIME -->

            <div class="form-group">

              <label>Arrival Time</label>

              <input
                v-model="scheduleForm.arriveTime"
                type="time"
                required
              />

            </div>

          </div>

          <div class="modal-actions">

            <button
              type="button"
              class="cancel-btn"
              @click="closeModal"
            >
              Cancel
            </button>

            <button
              type="submit"
              class="primary-btn"
            >
              {{
                isEditing
                  ? 'Save Changes'
                  : 'Add Schedule'
              }}
            </button>

          </div>

        </form>

      </div>

    </div>

    <!-- DELETE MODAL -->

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
          Delete Schedule?
        </h2>

        <p>
          Are you sure you want to delete schedule
          <strong>
            #{{ scheduleToDelete?.scheduleId }}
          </strong>?
        </p>

        <div
          v-if="scheduleToDelete?.route"
          class="delete-route"
        >
          {{ scheduleToDelete.route.routeOrigin }}
          →
          {{ scheduleToDelete.route.routeDestination }}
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
            @click="deleteSchedule"
          >
            Delete Schedule
          </button>

        </div>

      </div>

    </div>

  </div>
</template>

<style scoped>
.schedule-page {
  width: 100%;
}

/* HEADER */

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

/* PRIMARY BUTTON */

.primary-btn {
  padding: 9px 15px;

  border: none;
  border-radius: 5px;

  background: #2451eb;
  color: white;

  font-size: 13px;

  cursor: pointer;
}

.primary-btn:hover {
  background: #173ecb;
}

/* TABLE */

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

  font-size: 13px;
}

.toolbar input:focus {
  border-color: #2451eb;
}

.toolbar span {
  color: #777f8e;

  font-size: 12px;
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

  font-size: 11px;
  font-weight: 600;

  text-transform: uppercase;
}

td {
  padding: 13px 15px;

  border-top: 1px solid #edf0f4;

  color: #333a48;

  white-space: nowrap;

  font-size: 13px;
}

tbody tr:hover {
  background: #fafbff;
}

.route-name {
  color: #111827;

  font-weight: 500;
}

.price {
  color: #15803d;

  font-weight: 600;
}

/* ACTIONS */

.actions {
  display: flex;

  gap: 7px;
}

.edit-btn,
.delete-btn {
  padding: 6px 10px;

  border-radius: 4px;

  font-size: 12px;

  cursor: pointer;
}

.edit-btn {
  border: 1px solid #d6dae4;

  background: white;

  color: #374151;
}

.edit-btn:hover {
  border-color: #2451eb;

  color: #2451eb;
}

.delete-btn {
  border: 1px solid #ffd8d8;

  background: #fff5f5;

  color: #dc2626;
}

.delete-btn:hover {
  background: #fee2e2;
}

.empty {
  padding: 35px;

  text-align: center;

  color: #888f9c;
}

.error {
  margin-bottom: 15px;

  padding: 10px;

  border-radius: 4px;

  background: #fff1f1;

  color: #dc2626;

  font-size: 13px;
}

/* MODAL */

.modal-overlay {
  position: fixed;
  inset: 0;

  z-index: 1000;

  display: flex;
  justify-content: center;
  align-items: center;

  padding: 20px;

  background: rgba(10, 15, 45, 0.45);
}

.modal {
  width: 650px;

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

  font-size: 21px;
}

.modal-header p {
  margin: 5px 0 0;

  color: #777f8e;

  font-size: 13px;
}

.close-btn {
  border: none;

  background: transparent;

  color: #6b7280;

  font-size: 25px;

  cursor: pointer;
}

/* FORM */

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

  font-size: 13px;
}

.form-group input,
.form-group select {
  width: 100%;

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
  background: #f2f3f5;

  color: #777f8e;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;

  gap: 9px;

  margin-top: 24px;
}

.cancel-btn {
  padding: 9px 15px;

  border: 1px solid #d6dae4;
  border-radius: 5px;

  background: white;

  color: #374151;

  font-size: 13px;

  cursor: pointer;
}

.cancel-btn:hover {
  background: #f5f6f8;
}

/* DELETE MODAL */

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

  font-size: 14px;
}

.delete-route {
  margin-top: 8px;

  color: #111827;

  font-size: 13px;
  font-weight: 600;
}

.delete-warning {
  display: block;

  margin-top: 8px;

  color: #8a91a0;

  font-size: 12px;
}

.delete-actions {
  display: flex;
  justify-content: center;

  gap: 10px;

  margin-top: 25px;
}

.danger-btn {
  padding: 9px 15px;

  border: none;
  border-radius: 5px;

  background: #dc2626;
  color: white;

  font-size: 13px;

  cursor: pointer;
}

.danger-btn:hover {
  background: #b91c1c;
}

/* RESPONSIVE */

@media (max-width: 700px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;

    gap: 15px;
  }

  .toolbar {
    flex-direction: column;
    align-items: flex-start;

    gap: 10px;
  }

  .toolbar input {
    width: 100%;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
