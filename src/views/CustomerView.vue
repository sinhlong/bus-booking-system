<script setup lang="ts">
import { API_URL, isAdmin, onlyPhoneChars, readApiError } from '@/config/api'
import { computed, onMounted, ref } from 'vue'

const canDelete = isAdmin()

type Customer = {
  customerId: number
  customerName: string
  customerNumberPhone: string
  customerGender: string
  customerAddress: string
}

const customers = ref<Customer[]>([])
const search = ref('')
const errorMessage = ref('')

const showModal = ref(false)
const isEditing = ref(false)

const showDeleteModal = ref(false)
const customerToDelete = ref<Customer | null>(null)

const customerForm = ref<Customer>({
  customerId: 0,
  customerName: '',
  customerNumberPhone: '',
  customerGender: '',
  customerAddress: '',
})

const filteredCustomers = computed(() => {
  const keyword = search.value.toLowerCase()

  return customers.value.filter(
    (customer) =>
      customer.customerName.toLowerCase().includes(keyword) ||
      customer.customerNumberPhone.toLowerCase().includes(keyword) ||
      customer.customerAddress.toLowerCase().includes(keyword),
  )
})

const loadCustomers = async () => {
  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/customer`,
      {
        headers: {
          Authorization: `Bearer ${token}`,
        },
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

const openCreateModal = () => {
  isEditing.value = false

  customerForm.value = {
    customerId: 0,
    customerName: '',
    customerNumberPhone: '',
    customerGender: '',
    customerAddress: '',
  }

  showModal.value = true
}

const openEditModal = (customer: Customer) => {
  isEditing.value = true

  customerForm.value = {
    ...customer,
  }

  showModal.value = true
}

const closeModal = () => {
  showModal.value = false
}

const saveCustomer = async () => {
  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const url = isEditing.value
      ? `${API_URL}/api/customer/${customerForm.value.customerId}`
      : `${API_URL}/api/customer`

    const response = await fetch(url, {
      method: isEditing.value ? 'PUT' : 'POST',

      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
      },

      body: JSON.stringify(
        isEditing.value
          ? customerForm.value
          : { ...customerForm.value, customerId: undefined },
      ),
    })

    if (!response.ok) {
      errorMessage.value = await readApiError(
        response,
        isEditing.value ? 'Failed to update customer' : 'Failed to create customer',
      )

      return
    }

    closeModal()
    await loadCustomers()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

const requestDeleteCustomer = (customer: Customer) => {
  customerToDelete.value = customer
  showDeleteModal.value = true
}

const closeDeleteModal = () => {
  showDeleteModal.value = false
  customerToDelete.value = null
}

const deleteCustomer = async () => {
  if (!customerToDelete.value) return

  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/customer/${customerToDelete.value.customerId}`,
      {
        method: 'DELETE',

        headers: {
          Authorization: `Bearer ${token}`,
        },
      },
    )

    if (!response.ok) {
      closeDeleteModal()
      errorMessage.value = await readApiError(response, 'Failed to delete customer')
      return
    }

    closeDeleteModal()
    await loadCustomers()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

onMounted(loadCustomers)
</script>

<template>
  <div class="customer-page">

    <!-- PAGE HEADER -->

    <div class="page-header">

      <div>
        <h1>Customers</h1>

        <p>
          Manage customer information and records
        </p>
      </div>

      <button
        class="primary-btn"
        @click="openCreateModal"
      >
        + Add Customer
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
          placeholder="Search customers..."
        />

        <span>
          {{ filteredCustomers.length }} customers
        </span>

      </div>

      <div class="table-wrapper">

        <table>

          <thead>
          <tr>
            <th>ID</th>
            <th>Customer Name</th>
            <th>Phone</th>
            <th>Gender</th>
            <th>Address</th>
            <th>Actions</th>
          </tr>
          </thead>

          <tbody>

          <tr
            v-for="customer in filteredCustomers"
            :key="customer.customerId"
          >

            <td>
              #{{ customer.customerId }}
            </td>

            <td class="customer-name">
              {{ customer.customerName }}
            </td>

            <td>
              {{ customer.customerNumberPhone }}
            </td>

            <td>
                <span class="gender-badge">
                  {{ customer.customerGender }}
                </span>
            </td>

            <td>
              {{ customer.customerAddress }}
            </td>

            <td>

              <div class="actions">

                <button
                  class="edit-btn"
                  @click="openEditModal(customer)"
                >
                  Edit
                </button>

                <button
                  v-if="canDelete"
                  class="delete-btn"
                  @click="requestDeleteCustomer(customer)"
                >
                  Delete
                </button>

              </div>

            </td>

          </tr>

          <tr v-if="filteredCustomers.length === 0">

            <td
              colspan="6"
              class="empty"
            >
              No customers found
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
              {{ isEditing ? 'Edit Customer' : 'Add Customer' }}
            </h2>

            <p>
              {{
                isEditing
                  ? 'Update customer information'
                  : 'Enter customer information'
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

        <form @submit.prevent="saveCustomer">

          <div v-if="errorMessage" class="error-message modal-error">
            {{ errorMessage }}
          </div>

          <div class="form-grid">

            <div v-if="isEditing" class="form-group">

              <label>
                Customer ID
              </label>

              <input
                v-model.number="customerForm.customerId"
                type="number"
                disabled
              />

            </div>

            <div class="form-group">

              <label>
                Customer Name
              </label>

              <input
                v-model="customerForm.customerName"
                type="text"
                placeholder="Customer name"
                required
              />

            </div>

            <div class="form-group">

              <label>
                Phone Number
              </label>

              <input
                :value="customerForm.customerNumberPhone"
                @input="(e) => {
                  const el = e.target as HTMLInputElement
                  el.value = onlyPhoneChars(el.value)
                  customerForm.customerNumberPhone = el.value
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

              <label>
                Gender
              </label>

              <select
                v-model="customerForm.customerGender"
                required
              >

                <option
                  value=""
                  disabled
                >
                  Select gender
                </option>

                <option value="Male">
                  Male
                </option>

                <option value="Female">
                  Female
                </option>

              </select>

            </div>

            <div class="form-group full-width">

              <label>
                Address
              </label>

              <input
                v-model="customerForm.customerAddress"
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
                  : 'Add Customer'
              }}
            </button>

          </div>

        </form>

      </div>

    </div>

    <!-- DELETE CONFIRMATION MODAL -->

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
          Delete Customer?
        </h2>

        <p>
          Are you sure you want to delete
          <strong>
            {{ customerToDelete?.customerName }}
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
            @click="deleteCustomer"
          >
            Delete Customer
          </button>

        </div>

      </div>

    </div>

  </div>
</template>

<style scoped>
.customer-page {
  width: 100%;
}

/* PAGE HEADER */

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

  font-size: 13px;

  color: #747b89;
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

.customer-name {
  font-weight: 500;

  color: #111827;
}

/* GENDER BADGE */

.gender-badge {
  display: inline-block;

  padding: 4px 9px;

  border-radius: 12px;

  background: #edf2ff;

  color: #2451eb;

  font-size: 11px;
}

/* ACTION BUTTONS */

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

/* EMPTY */

.empty {
  padding: 35px;

  text-align: center;

  color: #888f9c;
}

/* ERROR */

.error {
  margin-bottom: 15px;

  padding: 10px;

  border-radius: 4px;

  background: #fff1f1;

  color: #dc2626;

  font-size: 13px;
}

/* MODAL OVERLAY */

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

/* ADD / EDIT MODAL */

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
