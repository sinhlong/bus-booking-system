<script setup lang="ts">
import { API_URL, isAdmin, readApiError } from '@/config/api'
import { computed, onMounted, ref } from 'vue'

const canDelete = isAdmin()

type Bus = {
  busId: number
  busPlateNo: string
  busType: string
  busTotalSeat: number
  busStatus: string
}

const buses = ref<Bus[]>([])
const search = ref('')
const errorMessage = ref('')

const showModal = ref(false)
const isEditing = ref(false)

const showDeleteModal = ref(false)
const busToDelete = ref<Bus | null>(null)

const busForm = ref<Bus>({
  busId: 0,
  busPlateNo: '',
  busType: '',
  busTotalSeat: 0,
  busStatus: '',
})

const filteredBuses = computed(() => {
  const keyword = search.value.toLowerCase()

  return buses.value.filter(
    (bus) =>
      bus.busPlateNo.toLowerCase().includes(keyword) ||
      bus.busType.toLowerCase().includes(keyword) ||
      bus.busStatus.toLowerCase().includes(keyword),
  )
})

const loadBuses = async () => {
  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/bus`,
      {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      },
    )

    if (!response.ok) {
      errorMessage.value = 'Failed to load buses'
      return
    }

    buses.value = await response.json()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

const openCreateModal = () => {
  isEditing.value = false

  busForm.value = {
    busId: 0,
    busPlateNo: '',
    busType: '',
    busTotalSeat: 0,
    busStatus: '',
  }

  showModal.value = true
}

const openEditModal = (bus: Bus) => {
  isEditing.value = true

  busForm.value = {
    ...bus,
  }

  showModal.value = true
}

const closeModal = () => {
  showModal.value = false
}

const saveBus = async () => {
  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const url = isEditing.value
      ? `${API_URL}/api/bus/${busForm.value.busId}`
      : `${API_URL}/api/bus`

    const response = await fetch(url, {
      method: isEditing.value ? 'PUT' : 'POST',

      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
      },

      body: JSON.stringify(
        isEditing.value
          ? busForm.value
          : { ...busForm.value, busId: undefined },
      ),
    })

    if (!response.ok) {
      errorMessage.value = await readApiError(
        response,
        isEditing.value ? 'Failed to update bus' : 'Failed to create bus',
      )

      return
    }

    closeModal()
    await loadBuses()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

const requestDeleteBus = (bus: Bus) => {
  busToDelete.value = bus
  showDeleteModal.value = true
}

const closeDeleteModal = () => {
  showDeleteModal.value = false
  busToDelete.value = null
}

const deleteBus = async () => {
  if (!busToDelete.value) return

  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/bus/${busToDelete.value.busId}`,
      {
        method: 'DELETE',

        headers: {
          Authorization: `Bearer ${token}`,
        },
      },
    )

    if (!response.ok) {
      closeDeleteModal()
      errorMessage.value = await readApiError(response, 'Failed to delete bus')
      return
    }

    closeDeleteModal()
    await loadBuses()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

const statusClass = (status: string) => {
  return status.toLowerCase().replace(/\s+/g, '-')
}

onMounted(loadBuses)
</script>

<template>
  <div class="bus-page">

    <!-- PAGE HEADER -->

    <div class="page-header">

      <div>
        <h1>Buses</h1>
        <p>Manage buses and vehicle information</p>
      </div>

      <button
        class="primary-btn"
        @click="openCreateModal"
      >
        + Add Bus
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
          placeholder="Search buses..."
        />

        <span>
          {{ filteredBuses.length }} buses
        </span>

      </div>

      <div class="table-wrapper">

        <table>

          <thead>
          <tr>
            <th>ID</th>
            <th>Plate Number</th>
            <th>Bus Type</th>
            <th>Total Seats</th>
            <th>Status</th>
            <th>Actions</th>
          </tr>
          </thead>

          <tbody>

          <tr
            v-for="bus in filteredBuses"
            :key="bus.busId"
          >

            <td>
              #{{ bus.busId }}
            </td>

            <td class="plate-number">
              {{ bus.busPlateNo }}
            </td>

            <td>
              {{ bus.busType }}
            </td>

            <td>
              {{ bus.busTotalSeat }}
            </td>

            <td>
                <span
                  class="status-badge"
                  :class="statusClass(bus.busStatus)"
                >
                  {{ bus.busStatus }}
                </span>
            </td>

            <td>

              <div class="actions">

                <button
                  class="edit-btn"
                  @click="openEditModal(bus)"
                >
                  Edit
                </button>

                <button
                  v-if="canDelete"
                  class="delete-btn"
                  @click="requestDeleteBus(bus)"
                >
                  Delete
                </button>

              </div>

            </td>

          </tr>

          <tr v-if="filteredBuses.length === 0">

            <td
              colspan="6"
              class="empty"
            >
              No buses found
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
              {{ isEditing ? 'Edit Bus' : 'Add Bus' }}
            </h2>

            <p>
              {{
                isEditing
                  ? 'Update bus information'
                  : 'Enter bus information'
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

        <form @submit.prevent="saveBus">

          <div v-if="errorMessage" class="error-message modal-error">
            {{ errorMessage }}
          </div>

          <div class="form-grid">

            <div v-if="isEditing" class="form-group">

              <label>Bus ID</label>

              <input
                v-model.number="busForm.busId"
                type="number"
                disabled
              />

            </div>

            <div class="form-group">

              <label>Plate Number</label>

              <input
                v-model="busForm.busPlateNo"
                type="text"
                placeholder="2AB-1234"
                required
              />

            </div>

            <div class="form-group">

              <label>Bus Type</label>

              <input
                v-model="busForm.busType"
                type="text"
                placeholder="VIP"
                required
              />

            </div>

            <div class="form-group">

              <label>Total Seats</label>

              <input
                v-model.number="busForm.busTotalSeat"
                type="number"
                min="1"
                placeholder="45"
                required
              />

            </div>

            <div class="form-group full-width">

              <label>Status</label>

              <select
                v-model="busForm.busStatus"
                required
              >
                <option
                  value=""
                  disabled
                >
                  Select status
                </option>

                <option value="Active">
                  Active
                </option>

                <option value="Inactive">
                  Inactive
                </option>

                <option value="Maintenance">
                  Maintenance
                </option>
              </select>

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
                  : 'Add Bus'
              }}
            </button>

          </div>

        </form>

      </div>

    </div>

    <!-- DELETE CONFIRMATION -->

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
          Delete Bus?
        </h2>

        <p>
          Are you sure you want to delete bus
          <strong>
            {{ busToDelete?.busPlateNo }}
          </strong>?
        </p>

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
            @click="deleteBus"
          >
            Delete Bus
          </button>

        </div>

      </div>

    </div>

  </div>
</template>

<style scoped>
.bus-page {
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

  font-size: 27px;
  font-weight: 600;

  color: #111827;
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
  border: 1px solid #e5e7eb;

  background: white;

  overflow: hidden;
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

  font-size: 11px;
  font-weight: 600;

  text-transform: uppercase;
}

td {
  padding: 13px 15px;

  border-top: 1px solid #edf0f4;

  color: #333a48;

  font-size: 13px;
}

tbody tr:hover {
  background: #fafbff;
}

.plate-number {
  color: #111827;

  font-weight: 600;
}

/* STATUS */

.status-badge {
  display: inline-block;

  padding: 4px 9px;

  border-radius: 12px;

  background: #edf2ff;
  color: #2451eb;

  font-size: 11px;
}

.status-badge.active {
  background: #ecfdf3;
  color: #15803d;
}

.status-badge.inactive {
  background: #f3f4f6;
  color: #6b7280;
}

.status-badge.maintenance {
  background: #fff7e6;
  color: #b56b00;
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
  width: 560px;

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

.full-width {
  grid-column: 1 / -1;
}

/* MODAL ACTIONS */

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

/* DELETE */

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

  .full-width {
    grid-column: auto;
  }
}
</style>
