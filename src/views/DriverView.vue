<script setup lang="ts">
import { API_URL, isAdmin, onlyPhoneChars, readApiError } from '@/config/api'
import { computed, onMounted, ref } from 'vue'

const canDelete = isAdmin()

type Driver = {
  driverId: number
  driverName: string
  driverNumberPhone: string
  driverLicenseNo: string
  driverExperience: number
  driverAddress: string
}

const drivers = ref<Driver[]>([])
const search = ref('')
const errorMessage = ref('')

const showModal = ref(false)
const isEditing = ref(false)

const showDeleteModal = ref(false)
const driverToDelete = ref<Driver | null>(null)

const driverForm = ref<Driver>({
  driverId: 0,
  driverName: '',
  driverNumberPhone: '',
  driverLicenseNo: '',
  driverExperience: 0,
  driverAddress: '',
})

const filteredDrivers = computed(() => {
  const keyword = search.value.toLowerCase()

  return drivers.value.filter(
    (driver) =>
      driver.driverName.toLowerCase().includes(keyword) ||
      driver.driverNumberPhone.toLowerCase().includes(keyword) ||
      driver.driverLicenseNo.toLowerCase().includes(keyword) ||
      driver.driverAddress.toLowerCase().includes(keyword),
  )
})

const loadDrivers = async () => {
  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/driver`,
      {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      },
    )

    if (!response.ok) {
      errorMessage.value = 'Failed to load drivers'
      return
    }

    drivers.value = await response.json()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

const openCreateModal = () => {
  isEditing.value = false

  driverForm.value = {
    driverId: 0,
    driverName: '',
    driverNumberPhone: '',
    driverLicenseNo: '',
    driverExperience: 0,
    driverAddress: '',
  }

  showModal.value = true
}

const openEditModal = (driver: Driver) => {
  isEditing.value = true

  driverForm.value = {
    ...driver,
  }

  showModal.value = true
}

const closeModal = () => {
  showModal.value = false
}

const saveDriver = async () => {
  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const url = isEditing.value
      ? `${API_URL}/api/driver/${driverForm.value.driverId}`
      : `${API_URL}/api/driver`

    const response = await fetch(url, {
      method: isEditing.value ? 'PUT' : 'POST',

      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
      },

      body: JSON.stringify(
        isEditing.value
          ? driverForm.value
          : { ...driverForm.value, driverId: undefined },
      ),
    })

    if (!response.ok) {
      errorMessage.value = await readApiError(
        response,
        isEditing.value ? 'Failed to update driver' : 'Failed to create driver',
      )

      return
    }

    closeModal()
    await loadDrivers()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

const requestDeleteDriver = (driver: Driver) => {
  driverToDelete.value = driver
  showDeleteModal.value = true
}

const closeDeleteModal = () => {
  showDeleteModal.value = false
  driverToDelete.value = null
}

const deleteDriver = async () => {
  if (!driverToDelete.value) return

  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/driver/${driverToDelete.value.driverId}`,
      {
        method: 'DELETE',

        headers: {
          Authorization: `Bearer ${token}`,
        },
      },
    )

    if (!response.ok) {
      closeDeleteModal()
      errorMessage.value = await readApiError(response, 'Failed to delete driver')
      return
    }

    closeDeleteModal()
    await loadDrivers()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

onMounted(loadDrivers)
</script>

<template>
  <div class="driver-page">

    <!-- PAGE HEADER -->

    <div class="page-header">
      <div>
        <h1>Drivers</h1>
        <p>Manage driver information and assignments</p>
      </div>

      <button
        class="primary-btn"
        @click="openCreateModal"
      >
        + Add Driver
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
          placeholder="Search drivers..."
        />

        <span>
          {{ filteredDrivers.length }} drivers
        </span>

      </div>

      <div class="table-wrapper">

        <table>

          <thead>
          <tr>
            <th>ID</th>
            <th>Driver Name</th>
            <th>Phone</th>
            <th>License No.</th>
            <th>Experience</th>
            <th>Address</th>
            <th>Actions</th>
          </tr>
          </thead>

          <tbody>

          <tr
            v-for="driver in filteredDrivers"
            :key="driver.driverId"
          >

            <td>
              #{{ driver.driverId }}
            </td>

            <td class="driver-name">
              {{ driver.driverName }}
            </td>

            <td>
              {{ driver.driverNumberPhone }}
            </td>

            <td>
              {{ driver.driverLicenseNo }}
            </td>

            <td>
              {{ driver.driverExperience }} years
            </td>

            <td>
              {{ driver.driverAddress }}
            </td>

            <td>
              <div class="actions">

                <button
                  class="edit-btn"
                  @click="openEditModal(driver)"
                >
                  Edit
                </button>

                <button
                  v-if="canDelete"
                  class="delete-btn"
                  @click="requestDeleteDriver(driver)"
                >
                  Delete
                </button>

              </div>
            </td>

          </tr>

          <tr v-if="filteredDrivers.length === 0">
            <td
              colspan="7"
              class="empty"
            >
              No drivers found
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
              {{ isEditing ? 'Edit Driver' : 'Add Driver' }}
            </h2>

            <p>
              {{
                isEditing
                  ? 'Update driver information'
                  : 'Enter driver information'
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

        <form @submit.prevent="saveDriver">

          <div v-if="errorMessage" class="error-message modal-error">
            {{ errorMessage }}
          </div>

          <div class="form-grid">

            <div v-if="isEditing" class="form-group">
              <label>Driver ID</label>

              <input
                v-model.number="driverForm.driverId"
                type="number"
                disabled
              />
            </div>

            <div class="form-group">
              <label>Driver Name</label>

              <input
                v-model="driverForm.driverName"
                type="text"
                placeholder="Driver name"
                required
              />
            </div>

            <div class="form-group">
              <label>Phone Number</label>

              <input
                :value="driverForm.driverNumberPhone"
                @input="(e) => {
                  const el = e.target as HTMLInputElement
                  el.value = onlyPhoneChars(el.value)
                  driverForm.driverNumberPhone = el.value
                }"
                type="tel"
                inputmode="numeric"
                maxlength="13"
                pattern="(\+855|0)?[0-9]{8,10}"
                title="Numbers only, 8 to 10 digits (e.g. 012345678)"
                placeholder="e.g. 012345678"
                required
              />
            </div>

            <div class="form-group">
              <label>License Number</label>

              <input
                v-model="driverForm.driverLicenseNo"
                type="text"
                placeholder="License number"
                required
              />
            </div>

            <div class="form-group">
              <label>Experience (years)</label>

              <input
                v-model.number="driverForm.driverExperience"
                type="number"
                min="0"
                required
              />
            </div>

            <div class="form-group">
              <label>Address</label>

              <input
                v-model="driverForm.driverAddress"
                type="text"
                placeholder="Address"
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
                  : 'Add Driver'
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

        <h2>Delete Driver?</h2>

        <p>
          Are you sure you want to delete
          <strong>
            {{ driverToDelete?.driverName }}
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
            @click="deleteDriver"
          >
            Delete Driver
          </button>

        </div>

      </div>

    </div>

  </div>
</template>

<style scoped>
.driver-page {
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

/* BUTTON */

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

.driver-name {
  font-weight: 500;
  color: #111827;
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
  width: 600px;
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

.form-group input {
  width: 100%;
  padding: 10px;

  border: 1px solid #d6dae4;
  border-radius: 5px;

  outline: none;
  font-size: 13px;
}

.form-group input:focus {
  border-color: #2451eb;
}

.form-group input:disabled {
  background: #f2f3f5;
  color: #777f8e;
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
}
</style>
