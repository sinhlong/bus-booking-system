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

type Schedule = {
  scheduleId: number
  route?: RouteData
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

type Payment = {
  paymentId: number
  booking?: Booking
  paymentMethod: string
  paymentTotalAmount: number
  paymentPaidAmount: number
  paymentStatus: string
}

type PaymentForm = {
  paymentId: number
  bookingId: number
  paymentMethod: string
  paymentPaidAmount: number
}

/* =========================
   DATA
========================= */

const payments = ref<Payment[]>([])
const bookings = ref<Booking[]>([])

const search = ref('')

const loading = ref(false)
const errorMessage = ref('')
const successMessage = ref('')

const showPaymentModal = ref(false)
const isEditing = ref(false)

const showDeleteModal = ref(false)
const paymentToDelete = ref<Payment | null>(null)

const paymentForm = ref<PaymentForm>({
  paymentId: 0,
  bookingId: 0,
  paymentMethod: 'Cash',
  paymentPaidAmount: 0,
})

/* =========================
   AUTH
========================= */

const authHeaders = () => ({
  Authorization: `Bearer ${localStorage.getItem('token')}`,
})

/* =========================
   SELECTED BOOKING
========================= */

const selectedBooking = computed(() => {
  return bookings.value.find(
    booking =>
      booking.bookingId === paymentForm.value.bookingId,
  )
})

/* =========================
   TOTAL PRICE
========================= */

const selectedTotalAmount = computed(() => {
  return Number(
    selectedBooking.value?.schedule?.price ?? 0,
  )
})

/* =========================
   REMAINING
========================= */

const remainingAmount = computed(() => {
  const total = selectedTotalAmount.value

  const paid = Number(
    paymentForm.value.paymentPaidAmount || 0,
  )

  return Math.max(
    total - paid,
    0,
  )
})

/* =========================
   PAYMENT STATUS PREVIEW
========================= */

const calculatedStatus = computed(() => {
  const total = selectedTotalAmount.value

  const paid = Number(
    paymentForm.value.paymentPaidAmount || 0,
  )

  if (paid <= 0) {
    return 'Unpaid'
  }

  if (paid < total) {
    return 'Partial'
  }

  return 'Paid'
})

/* =========================
   AVAILABLE BOOKINGS
========================= */

/*
  Show bookings that do NOT already
  have a payment.

  Cancelled bookings are hidden.

  While editing, keep the current
  booking visible.
*/

const availableBookings = computed(() => {
  return bookings.value.filter(booking => {

    if (
      booking.bookingStatus
        ?.toLowerCase() === 'cancelled'
    ) {
      return false
    }

    if (
      isEditing.value &&
      booking.bookingId ===
      paymentForm.value.bookingId
    ) {
      return true
    }

    const alreadyHasPayment =
      payments.value.some(
        payment =>
          payment.booking?.bookingId ===
          booking.bookingId,
      )

    return !alreadyHasPayment
  })
})

/* =========================
   SEARCH
========================= */

const filteredPayments = computed(() => {
  const keyword =
    search.value
      .toLowerCase()
      .trim()

  return payments.value.filter(payment => {

    const customer =
      payment.booking?.customer?.customerName
        ?.toLowerCase() ?? ''

    const route =
      `${
        payment.booking?.schedule?.route?.routeOrigin ?? ''
      } ${
        payment.booking?.schedule?.route?.routeDestination ?? ''
      }`.toLowerCase()

    const method =
      payment.paymentMethod
        ?.toLowerCase() ?? ''

    const status =
      payment.paymentStatus
        ?.toLowerCase() ?? ''

    return (
      customer.includes(keyword) ||
      route.includes(keyword) ||
      method.includes(keyword) ||
      status.includes(keyword) ||
      String(payment.paymentId).includes(keyword) ||
      String(
        payment.booking?.bookingId ?? '',
      ).includes(keyword)
    )
  })
})

/* =========================
   LOAD PAYMENTS
========================= */

const loadPayments = async () => {
  try {

    const response = await fetch(
      `${API_URL}/api/payment`,
      {
        headers: authHeaders(),
      },
    )

    if (!response.ok) {
      errorMessage.value =
        'Failed to load payments'

      return
    }

    payments.value =
      await response.json()

  } catch {

    errorMessage.value =
      'Cannot connect to server'
  }
}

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
      errorMessage.value =
        'Failed to load bookings'

      return
    }

    bookings.value =
      await response.json()

  } catch {

    errorMessage.value =
      'Cannot connect to server'
  }
}

/* =========================
   CREATE PAYMENT
========================= */

/*
  IMPORTANT FIX:

  Every time + Add Payment is clicked,
  reload bookings and payments first.

  So newly-created bookings such as
  Booking #5 will appear immediately.
*/

const openCreateModal = async () => {

  errorMessage.value = ''
  successMessage.value = ''

  isEditing.value = false

  loading.value = true

  try {

    await Promise.all([
      loadBookings(),
      loadPayments(),
    ])

    paymentForm.value = {
      paymentId: 0,
      bookingId: 0,
      paymentMethod: 'Cash',
      paymentPaidAmount: 0,
    }

    showPaymentModal.value = true

  } finally {

    loading.value = false
  }
}

/* =========================
   EDIT PAYMENT
========================= */

const openEditModal = (
  payment: Payment,
) => {

  errorMessage.value = ''
  successMessage.value = ''

  isEditing.value = true

  paymentForm.value = {
    paymentId:
    payment.paymentId,

    bookingId:
      payment.booking?.bookingId ?? 0,

    paymentMethod:
    payment.paymentMethod,

    paymentPaidAmount:
      Number(
        payment.paymentPaidAmount,
      ),
  }

  showPaymentModal.value = true
}

/* =========================
   CLOSE PAYMENT MODAL
========================= */

const closePaymentModal = () => {

  showPaymentModal.value = false

  errorMessage.value = ''
}

/* =========================
   SAVE PAYMENT
========================= */

const savePayment = async () => {

  errorMessage.value = ''
  successMessage.value = ''

  /* PAYMENT ID: made by the database */

  /* BOOKING */

  if (
    paymentForm.value.bookingId <= 0
  ) {

    errorMessage.value =
      'Please select a booking'

    return
  }

  /* METHOD */

  if (
    !paymentForm.value.paymentMethod
  ) {

    errorMessage.value =
      'Please select payment method'

    return
  }

  const total =
    selectedTotalAmount.value

  const paid =
    Number(
      paymentForm.value.paymentPaidAmount,
    )

  /* PRICE */

  if (total <= 0) {

    errorMessage.value =
      'This booking has an invalid ticket price'

    return
  }

  /* PAID AMOUNT */

  if (paid < 0) {

    errorMessage.value =
      'Paid amount cannot be negative'

    return
  }

  if (paid > total) {

    errorMessage.value =
      `Paid amount cannot be more than $${total.toFixed(2)}`

    return
  }

  loading.value = true

  try {

    const token =
      localStorage.getItem('token')

    /*
      Backend calculates:
      - total amount
      - payment status

      Frontend sends only:
      - paymentId
      - bookingId
      - method
      - paid amount
    */

    const payload = {

      paymentId:
        isEditing.value
          ? paymentForm.value.paymentId
          : undefined,

      booking: {
        bookingId:
        paymentForm.value.bookingId,
      },

      paymentMethod:
      paymentForm.value.paymentMethod,

      paymentPaidAmount:
      paid,
    }

    const url =
      isEditing.value
        ? `${API_URL}/api/payment/${paymentForm.value.paymentId}`
        : `${API_URL}/api/payment`

    const response =
      await fetch(
        url,
        {
          method:
            isEditing.value
              ? 'PUT'
              : 'POST',

          headers: {
            'Content-Type':
              'application/json',

            Authorization:
              `Bearer ${token}`,
          },

          body:
            JSON.stringify(payload),
        },
      )

    if (!response.ok) {

      errorMessage.value =
        await readApiError(response, 'Failed to save payment')

      return
    }

    const paymentWasPaid =
      calculatedStatus.value ===
      'Paid'

    const wasEditing =
      isEditing.value

    closePaymentModal()

    if (paymentWasPaid) {

      successMessage.value =
        'Payment completed. Booking confirmed and ticket generated.'

    } else if (wasEditing) {

      successMessage.value =
        'Payment updated successfully'

    } else {

      successMessage.value =
        'Payment created successfully'
    }

    /*
      Reload everything after save.
    */

    await Promise.all([
      loadPayments(),
      loadBookings(),
    ])

  } catch {

    errorMessage.value =
      'Cannot connect to server'

  } finally {

    loading.value = false
  }
}

/* =========================
   DELETE PAYMENT
========================= */

const requestDeletePayment = (
  payment: Payment,
) => {

  errorMessage.value = ''

  paymentToDelete.value =
    payment

  showDeleteModal.value =
    true
}

const closeDeleteModal = () => {

  paymentToDelete.value =
    null

  showDeleteModal.value =
    false
}

const deletePayment = async () => {

  if (!paymentToDelete.value) {
    return
  }

  errorMessage.value = ''
  successMessage.value = ''

  try {

    const token =
      localStorage.getItem('token')

    const response =
      await fetch(
        `${API_URL}/api/payment/${paymentToDelete.value.paymentId}`,
        {
          method: 'DELETE',

          headers: {
            Authorization:
              `Bearer ${token}`,
          },
        },
      )

    if (!response.ok) {

      closeDeleteModal()

      errorMessage.value =
        await readApiError(response, 'Failed to delete payment')

      return
    }

    closeDeleteModal()

    successMessage.value =
      'Payment deleted successfully'

    await Promise.all([
      loadPayments(),
      loadBookings(),
    ])

  } catch {

    errorMessage.value =
      'Cannot connect to server'
  }
}

/* =========================
   STATUS CLASS
========================= */

const statusClass = (
  status: string,
) => {

  return status
    ?.toLowerCase()
    .replace(/\s+/g, '-')
}

/* =========================
   START
========================= */

onMounted(async () => {

  await Promise.all([
    loadPayments(),
    loadBookings(),
  ])
})
</script>

<template>

  <div class="payment-page">

    <!-- =========================
         HEADER
    ========================== -->

    <div class="page-header">

      <div>

        <h1>
          Payments
        </h1>

        <p>
          Manage booking payments
        </p>

      </div>

      <button
        class="primary-btn"
        :disabled="loading"
        @click="openCreateModal"
      >

        {{
          loading
            ? 'Loading...'
            : '+ Add Payment'
        }}

      </button>

    </div>

    <!-- =========================
         SUCCESS
    ========================== -->

    <div
      v-if="successMessage"
      class="success-message"
    >
      {{ successMessage }}
    </div>

    <!-- =========================
         ERROR
    ========================== -->

    <div
      v-if="
        errorMessage &&
        !showPaymentModal
      "
      class="error-message"
    >
      {{ errorMessage }}
    </div>

    <!-- =========================
         PAYMENT TABLE
    ========================== -->

    <div class="table-card">

      <!-- TOOLBAR -->

      <div class="toolbar">

        <input
          v-model="search"
          type="text"
          placeholder="Search payments..."
        />

        <span>
          {{ filteredPayments.length }}
          payments
        </span>

      </div>

      <!-- TABLE -->

      <div class="table-wrapper">

        <table>

          <thead>

          <tr>

            <th>ID</th>

            <th>
              Booking
            </th>

            <th>
              Customer
            </th>

            <th>
              Route
            </th>

            <th>
              Seat
            </th>

            <th>
              Method
            </th>

            <th>
              Total
            </th>

            <th>
              Paid
            </th>

            <th>
              Remaining
            </th>

            <th>
              Status
            </th>

            <th>
              Actions
            </th>

          </tr>

          </thead>

          <tbody>

          <tr
            v-for="
                payment in
                filteredPayments
              "
            :key="
                payment.paymentId
              "
          >

            <!-- PAYMENT ID -->

            <td>
              #{{ payment.paymentId }}
            </td>

            <!-- BOOKING -->

            <td>
              #{{
                payment.booking
                  ?.bookingId ?? '-'
              }}
            </td>

            <!-- CUSTOMER -->

            <td class="customer-name">

              {{
                payment.booking
                  ?.customer
                  ?.customerName
                ?? '-'
              }}

            </td>

            <!-- ROUTE -->

            <td>

                <span
                  v-if="
                    payment.booking
                      ?.schedule
                      ?.route
                  "
                >

                  {{
                    payment.booking
                      .schedule
                      .route
                      .routeOrigin
                  }}

                  →

                  {{
                    payment.booking
                      .schedule
                      .route
                      .routeDestination
                  }}

                </span>

              <span v-else>
                  -
                </span>

            </td>

            <!-- SEAT -->

            <td>

              {{
                payment.booking
                  ?.bookingSeatNo
                ?? '-'
              }}

            </td>

            <!-- METHOD -->

            <td>

              {{
                payment.paymentMethod
              }}

            </td>

            <!-- TOTAL -->

            <td class="money">

              ${{
                Number(
                  payment.paymentTotalAmount,
                ).toFixed(2)
              }}

            </td>

            <!-- PAID -->

            <td class="money">

              ${{
                Number(
                  payment.paymentPaidAmount,
                ).toFixed(2)
              }}

            </td>

            <!-- REMAINING -->

            <td>

              ${{
                Math.max(
                  Number(
                    payment.paymentTotalAmount,
                  ) -
                  Number(
                    payment.paymentPaidAmount,
                  ),
                  0,
                ).toFixed(2)
              }}

            </td>

            <!-- STATUS -->

            <td>

                <span
                  class="status-badge"
                  :class="
                    statusClass(
                      payment.paymentStatus,
                    )
                  "
                >

                  {{
                    payment.paymentStatus
                  }}

                </span>

            </td>

            <!-- ACTIONS -->

            <td>

              <div class="actions">

                <button
                  class="edit-btn"
                  @click="
                      openEditModal(
                        payment,
                      )
                    "
                >
                  Edit
                </button>

                <button
                  v-if="canDelete"
                  class="delete-btn"
                  @click="
                      requestDeletePayment(
                        payment,
                      )
                    "
                >
                  Delete
                </button>

              </div>

            </td>

          </tr>

          <!-- EMPTY -->

          <tr
            v-if="
                filteredPayments.length ===
                0
              "
          >

            <td
              colspan="11"
              class="empty"
            >
              No payments found
            </td>

          </tr>

          </tbody>

        </table>

      </div>

    </div>

    <!-- =========================
         ADD / EDIT PAYMENT MODAL
    ========================== -->

    <div
      v-if="showPaymentModal"
      class="modal-overlay"
      @click.self="
        closePaymentModal
      "
    >

      <div class="payment-modal">

        <!-- HEADER -->

        <div class="modal-header">

          <div>

            <h2>

              {{
                isEditing
                  ? 'Edit Payment'
                  : 'Create Payment'
              }}

            </h2>

            <p>
              Payment amount is based on the selected booking
            </p>

          </div>

          <button
            class="close-btn"
            @click="
              closePaymentModal
            "
          >
            ×
          </button>

        </div>

        <!-- ERROR -->

        <div
          v-if="errorMessage"
          class="error-message"
        >
          {{ errorMessage }}
        </div>

        <!-- =========================
             PAYMENT FORM
        ========================== -->

        <div class="form-grid">

          <!-- PAYMENT ID: made by the database, shown only when editing -->

          <div v-if="isEditing" class="form-group">

            <label>
              Payment ID
            </label>

            <input
              :value="'#' + paymentForm.paymentId"
              type="text"
              disabled
            />

          </div>

          <!-- METHOD -->

          <div class="form-group">

            <label>
              Payment Method
            </label>

            <select
              v-model="
                paymentForm.paymentMethod
              "
            >

              <option value="Cash">
                Cash
              </option>

              <option value="ABA">
                ABA
              </option>

              <option value="Wing">
                Wing
              </option>

              <option value="Card">
                Card
              </option>

              <option value="Bank Transfer">
                Bank Transfer
              </option>

              <option value="Online Payment">
                Online Payment
              </option>

            </select>

          </div>

          <!-- BOOKING -->

          <div class="form-group full-width">

            <label>
              Booking
            </label>

            <select
              v-model.number="
                paymentForm.bookingId
              "
              :disabled="isEditing"
            >

              <option
                :value="0"
                disabled
              >
                Select booking
              </option>

              <option
                v-for="
                  booking in
                    availableBookings
                "
                :key="
                  booking.bookingId
                "
                :value="
                  booking.bookingId
                "
              >

                #{{ booking.bookingId }}

                -

                {{
                  booking.customer
                    ?.customerName
                  ?? 'Unknown'
                }}

                |

                {{
                  booking.schedule
                    ?.route
                    ?.routeOrigin
                  ?? 'Unknown'
                }}

                →

                {{
                  booking.schedule
                    ?.route
                    ?.routeDestination
                  ?? 'Unknown'
                }}

                |

                Seat
                {{ booking.bookingSeatNo }}

              </option>

            </select>

          </div>

        </div>

        <!-- =========================
             SELECTED BOOKING INFO
        ========================== -->

        <div
          v-if="selectedBooking"
          class="booking-info"
        >

          <div class="booking-info-header">

            <div>

              <span>
                BOOKING
              </span>

              <strong>
                #{{ selectedBooking.bookingId }}
              </strong>

            </div>

            <span
              class="booking-status"
              :class="
                selectedBooking.bookingStatus
                  ?.toLowerCase()
              "
            >

              {{
                selectedBooking.bookingStatus
              }}

            </span>

          </div>

          <div class="booking-grid">

            <!-- CUSTOMER -->

            <div>

              <span>
                Passenger
              </span>

              <strong>

                {{
                  selectedBooking.customer
                    ?.customerName
                  ?? '-'
                }}

              </strong>

            </div>

            <!-- ROUTE -->

            <div>

              <span>
                Route
              </span>

              <strong>

                {{
                  selectedBooking.schedule
                    ?.route?.routeOrigin
                  ?? '-'
                }}

                →

                {{
                  selectedBooking.schedule
                    ?.route
                    ?.routeDestination
                  ?? '-'
                }}

              </strong>

            </div>

            <!-- DATE -->

            <div>

              <span>
                Date
              </span>

              <strong>

                {{
                  selectedBooking.schedule
                    ?.departDate ?? '-'
                }}

              </strong>

            </div>

            <!-- SEAT -->

            <div>

              <span>
                Seat
              </span>

              <strong>
                {{
                  selectedBooking
                    .bookingSeatNo
                }}
              </strong>

            </div>

          </div>

        </div>

        <!-- =========================
             PAYMENT SUMMARY
        ========================== -->

        <div
          v-if="selectedBooking"
          class="payment-summary"
        >

          <h3>
            Payment Summary
          </h3>

          <!-- PRICE -->

          <div class="summary-row">

            <span>
              Ticket Price
            </span>

            <strong>

              ${{
                selectedTotalAmount
                  .toFixed(2)
              }}

            </strong>

          </div>

          <!-- PAID INPUT -->

          <div class="paid-input">

            <label>
              Amount Received
            </label>

            <div class="money-input">

              <span>
                $
              </span>

              <input
                v-model.number="
                  paymentForm
                    .paymentPaidAmount
                "
                type="number"
                min="0"
                :max="
                  selectedTotalAmount
                "
                step="0.01"
              />

            </div>

          </div>

          <!-- REMAINING -->

          <div class="summary-row">

            <span>
              Remaining
            </span>

            <strong>

              ${{
                remainingAmount
                  .toFixed(2)
              }}

            </strong>

          </div>

          <!-- STATUS -->

          <div class="summary-row status-row">

            <span>
              Payment Status
            </span>

            <span
              class="status-badge"
              :class="
                calculatedStatus
                  .toLowerCase()
              "
            >

              {{ calculatedStatus }}

            </span>

          </div>

          <!-- PAID NOTE -->

          <div
            v-if="
              calculatedStatus ===
              'Paid'
            "
            class="paid-note"
          >

            Full payment will confirm the booking and generate its ticket automatically.

          </div>

          <!-- PARTIAL NOTE -->

          <div
            v-else-if="
              calculatedStatus ===
              'Partial'
            "
            class="partial-note"
          >

            Booking remains Pending until the full amount is paid.

          </div>

        </div>

        <!-- NO BOOKING -->

        <div
          v-else
          class="select-booking-message"
        >

          Select a booking to view its payment information.

        </div>

        <!-- ACTION -->

        <div class="modal-actions">

          <button
            class="cancel-btn"
            @click="
              closePaymentModal
            "
          >
            Cancel
          </button>

          <button
            class="primary-btn"
            :disabled="
              loading ||
              !selectedBooking
            "
            @click="
              savePayment
            "
          >

            {{
              loading
                ? 'Saving...'
                : isEditing
                  ? 'Save Payment'
                  : 'Confirm Payment'
            }}

          </button>

        </div>

      </div>

    </div>

    <!-- =========================
         DELETE MODAL
    ========================== -->

    <div
      v-if="showDeleteModal"
      class="modal-overlay"
      @click.self="
        closeDeleteModal
      "
    >

      <div class="delete-modal">

        <div class="delete-icon">
          !
        </div>

        <h2>
          Delete Payment?
        </h2>

        <p>

          Are you sure you want to delete payment

          <strong>
            #{{ paymentToDelete?.paymentId }}
          </strong>?

        </p>

        <div class="delete-info">

          Booking

          #{{
            paymentToDelete
              ?.booking
              ?.bookingId
          }}

          ·

          ${{
            Number(
              paymentToDelete
                ?.paymentPaidAmount
              ?? 0,
            ).toFixed(2)
          }}

        </div>

        <span class="delete-warning">
          This action cannot be undone.
        </span>

        <div class="delete-actions">

          <button
            class="cancel-btn"
            @click="
              closeDeleteModal
            "
          >
            Cancel
          </button>

          <button
            class="danger-btn"
            @click="
              deletePayment
            "
          >
            Delete Payment
          </button>

        </div>

      </div>

    </div>

  </div>

</template>

<style scoped>
.payment-page {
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

.primary-btn:disabled {
  opacity: 0.5;

  cursor: not-allowed;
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
   MESSAGE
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

.toolbar input:focus {
  border-color: #2451eb;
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

.money {
  color: #111827;

  font-weight: 600;
}

/* =========================
   STATUS
========================= */

.status-badge {
  display: inline-block;

  padding: 4px 9px;

  border-radius: 12px;

  font-size: 10px;
}

.status-badge.unpaid {
  background: #f3f4f6;

  color: #6b7280;
}

.status-badge.partial {
  background: #fff7e6;

  color: #b56b00;
}

.status-badge.paid {
  background: #ecfdf3;

  color: #15803d;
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
   PAYMENT MODAL
========================= */

.payment-modal {
  width: 720px;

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

.form-grid {
  display: grid;

  grid-template-columns: 1fr 1fr;

  gap: 16px;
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

.form-group input:disabled,
.form-group select:disabled {
  background: #f3f4f6;

  color: #777f8e;
}

.full-width {
  grid-column: 1 / -1;
}

/* =========================
   BOOKING INFO
========================= */

.booking-info {
  margin-top: 18px;

  overflow: hidden;

  border: 1px solid #e5e7eb;
  border-radius: 6px;
}

.booking-info-header {
  display: flex;
  justify-content: space-between;
  align-items: center;

  padding: 11px 14px;

  background: #f8f9fb;
}

.booking-info-header > div {
  display: flex;
  align-items: center;

  gap: 7px;
}

.booking-info-header span {
  color: #777f8e;

  font-size: 9px;
}

.booking-info-header strong {
  color: #111827;

  font-size: 12px;
}

.booking-status {
  padding: 4px 8px;

  border-radius: 12px;

  background: #fff7e6;

  color: #b56b00 !important;
}

.booking-status.confirmed {
  background: #ecfdf3;

  color: #15803d !important;
}

.booking-grid {
  display: grid;

  grid-template-columns:
    1fr 1.6fr 1fr 0.6fr;
}

.booking-grid > div {
  display: flex;
  flex-direction: column;

  gap: 4px;

  padding: 13px;

  border-right: 1px solid #edf0f4;
}

.booking-grid > div:last-child {
  border-right: none;
}

.booking-grid span {
  color: #888f9c;

  font-size: 9px;
}

.booking-grid strong {
  color: #111827;

  font-size: 11px;
}

/* =========================
   PAYMENT SUMMARY
========================= */

.payment-summary {
  margin-top: 18px;

  padding: 18px;

  border: 1px solid #e5e7eb;
  border-radius: 6px;

  background: #fcfdff;
}

.payment-summary h3 {
  margin: 0 0 14px;

  color: #111827;

  font-size: 14px;
}

.summary-row {
  display: flex;
  justify-content: space-between;

  padding: 10px 0;

  border-bottom: 1px solid #edf0f4;

  font-size: 12px;
}

.summary-row span {
  color: #6b7280;
}

.summary-row strong {
  color: #111827;
}

/* =========================
   PAID INPUT
========================= */

.paid-input {
  padding: 14px 0;

  border-bottom: 1px solid #edf0f4;
}

.paid-input label {
  display: block;

  margin-bottom: 7px;

  color: #374151;

  font-size: 11px;
}

.money-input {
  display: flex;
  align-items: center;

  overflow: hidden;

  border: 1px solid #d6dae4;
  border-radius: 5px;

  background: white;
}

.money-input > span {
  padding: 10px 12px;

  border-right: 1px solid #e5e7eb;

  background: #f8f9fb;

  color: #6b7280;
}

.money-input input {
  width: 100%;

  padding: 10px;

  border: none;

  outline: none;

  font-size: 13px;
}

.status-row {
  align-items: center;
}

/* =========================
   NOTES
========================= */

.paid-note,
.partial-note {
  margin-top: 13px;

  padding: 10px;

  border-radius: 5px;

  font-size: 10px;

  line-height: 1.5;
}

.paid-note {
  background: #ecfdf3;

  color: #15803d;
}

.partial-note {
  background: #fff7e6;

  color: #a16207;
}

/* =========================
   SELECT BOOKING MESSAGE
========================= */

.select-booking-message {
  margin-top: 18px;

  padding: 40px;

  border: 1px dashed #d6dae4;
  border-radius: 6px;

  color: #8a91a0;

  text-align: center;

  font-size: 11px;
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

  max-width: 100%;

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

@media (max-width: 750px) {

  .form-grid {
    grid-template-columns: 1fr;
  }

  .full-width {
    grid-column: auto;
  }

  .booking-grid {
    grid-template-columns: 1fr 1fr;
  }

  .booking-grid > div {
    border-bottom: 1px solid #edf0f4;
  }
}
</style>
