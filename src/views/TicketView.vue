<script setup lang="ts">
import { API_URL } from '@/config/api'
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import QRCode from 'qrcode'

type Customer = {
  customerId: number
  customerName: string
  customerNumberPhone?: string
}

type RouteData = {
  routeId: number
  routeOrigin: string
  routeDestination: string
  routeDistance?: number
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
  route?: RouteData
  bus?: Bus
  driver?: Driver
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

type Ticket = {
  ticketId: number
  booking?: Booking
  ticketNumber: string
  ticketQrCode: string
}

const tickets = ref<Ticket[]>([])

const search = ref('')
const loading = ref(false)
const errorMessage = ref('')

const showTicketModal = ref(false)
const selectedTicket = ref<Ticket | null>(null)

/* Real, scannable QR code made from the ticket's QR value */
const qrImage = ref('')

watch(selectedTicket, async (ticket) => {
  qrImage.value = ''
  if (!ticket) return
  const value = ticket.ticketQrCode || ticket.ticketNumber
  try {
    qrImage.value = await QRCode.toDataURL(value, { width: 160, margin: 1 })
  } catch {
    qrImage.value = ''
  }
})

/* =========================
   AUTH
========================= */

const authHeaders = () => ({
  Authorization:
    `Bearer ${localStorage.getItem('token')}`,
})

/* =========================
   FILTER
========================= */

const filteredTickets = computed(() => {
  const keyword = search.value
    .toLowerCase()
    .trim()

  return tickets.value.filter(ticket => {
    const customer =
      ticket.booking?.customer?.customerName
        ?.toLowerCase() ?? ''

    const route =
      `${
        ticket.booking?.schedule?.route?.routeOrigin ?? ''
      } ${
        ticket.booking?.schedule?.route?.routeDestination ?? ''
      }`.toLowerCase()

    const ticketNumber =
      ticket.ticketNumber
        ?.toLowerCase() ?? ''

    const seat =
      ticket.booking?.bookingSeatNo
        ?.toLowerCase() ?? ''

    return (
      customer.includes(keyword) ||
      route.includes(keyword) ||
      ticketNumber.includes(keyword) ||
      seat.includes(keyword) ||
      String(ticket.ticketId).includes(keyword) ||
      String(
        ticket.booking?.bookingId ?? '',
      ).includes(keyword)
    )
  })
})

/* =========================
   LOAD TICKETS
========================= */

const loadTickets = async () => {
  loading.value = true
  errorMessage.value = ''

  try {
    const response = await fetch(
      `${API_URL}/api/ticket`,
      {
        headers: authHeaders(),
      },
    )

    if (!response.ok) {
      errorMessage.value =
        'Failed to load tickets'
      return
    }

    tickets.value =
      await response.json()

  } catch {
    errorMessage.value =
      'Cannot connect to server'

  } finally {
    loading.value = false
  }
}

/* =========================
   VIEW
========================= */

const viewTicket = (
  ticket: Ticket,
) => {
  selectedTicket.value = ticket
  showTicketModal.value = true
}

const closeTicket = () => {
  showTicketModal.value = false
  selectedTicket.value = null
}

/* =========================
   PRINT
========================= */

const printTicket = async (
  ticket?: Ticket,
) => {

  if (ticket) {
    selectedTicket.value = ticket
    showTicketModal.value = true

    await nextTick()
  }

  window.print()
}

/* =========================
   FORMAT
========================= */

const money = (
  amount?: number,
) => {
  return Number(amount ?? 0)
    .toFixed(2)
}

/* =========================
   START
========================= */

onMounted(loadTickets)
</script>

<template>
  <div class="ticket-page">

    <!-- =========================
         HEADER
    ========================== -->

    <div class="page-header">

      <div>
        <h1>Tickets</h1>

        <p>
          View and print tickets generated from completed payments
        </p>
      </div>

    </div>

    <!-- ERROR -->

    <div
      v-if="errorMessage"
      class="error-message"
    >
      {{ errorMessage }}
    </div>

    <!-- =========================
         TABLE
    ========================== -->

    <div class="table-card">

      <div class="toolbar">

        <input
          v-model="search"
          type="text"
          placeholder="Search tickets..."
        />

        <span>
          {{ filteredTickets.length }}
          tickets
        </span>

      </div>

      <div class="table-wrapper">

        <table>

          <thead>
          <tr>
            <th>Ticket</th>
            <th>Booking</th>
            <th>Passenger</th>
            <th>Route</th>
            <th>Date</th>
            <th>Bus</th>
            <th>Seat</th>
            <th>Price</th>
            <th>Status</th>
            <th>Actions</th>
          </tr>
          </thead>

          <tbody>

          <tr
            v-for="ticket in filteredTickets"
            :key="ticket.ticketId"
          >

            <!-- TICKET -->

            <td class="ticket-number">
              {{ ticket.ticketNumber }}
            </td>

            <!-- BOOKING -->

            <td>
              #{{ ticket.booking?.bookingId ?? '-' }}
            </td>

            <!-- CUSTOMER -->

            <td class="passenger-name">
              {{
                ticket.booking?.customer
                  ?.customerName ?? '-'
              }}
            </td>

            <!-- ROUTE -->

            <td>

                <span
                  v-if="
                    ticket.booking?.schedule?.route
                  "
                >

                  {{
                    ticket.booking.schedule
                      .route.routeOrigin
                  }}

                  →

                  {{
                    ticket.booking.schedule
                      .route.routeDestination
                  }}

                </span>

              <span v-else>
                  -
                </span>

            </td>

            <!-- DATE -->

            <td>
              {{
                ticket.booking?.schedule
                  ?.departDate ?? '-'
              }}
            </td>

            <!-- BUS -->

            <td>
              {{
                ticket.booking?.schedule
                  ?.bus?.busPlateNo ?? '-'
              }}
            </td>

            <!-- SEAT -->

            <td>

                <span class="seat-badge">
                  {{
                    ticket.booking?.bookingSeatNo
                    ?? '-'
                  }}
                </span>

            </td>

            <!-- PRICE -->

            <td class="price">
              ${{
                money(
                  ticket.booking?.schedule
                    ?.price,
                )
              }}
            </td>

            <!-- STATUS -->

            <td>

                <span class="status-badge">
                  Issued
                </span>

            </td>

            <!-- ACTION -->

            <td>

              <div class="actions">

                <button
                  class="view-btn"
                  @click="
                      viewTicket(ticket)
                    "
                >
                  View
                </button>

                <button
                  class="print-btn"
                  @click="
                      printTicket(ticket)
                    "
                >
                  Print
                </button>

              </div>

            </td>

          </tr>

          <!-- EMPTY -->

          <tr
            v-if="
                !loading &&
                filteredTickets.length === 0
              "
          >

            <td
              colspan="10"
              class="empty"
            >
              No tickets found
            </td>

          </tr>

          <!-- LOADING -->

          <tr v-if="loading">

            <td
              colspan="10"
              class="empty"
            >
              Loading tickets...
            </td>

          </tr>

          </tbody>

        </table>

      </div>

    </div>

    <!-- =========================
         TICKET MODAL
    ========================== -->

    <div
      v-if="
        showTicketModal &&
        selectedTicket
      "
      class="modal-overlay"
      @click.self="closeTicket"
    >

      <div class="ticket-modal">

        <!-- MODAL TOP -->

        <div class="modal-top no-print">

          <div>
            <h2>
              Ticket Details
            </h2>

            <p>
              Passenger travel ticket
            </p>
          </div>

          <button
            class="close-btn"
            @click="closeTicket"
          >
            ×
          </button>

        </div>

        <!-- =========================
             PRINTABLE TICKET
        ========================== -->

        <div
          id="print-ticket"
          class="ticket-preview"
        >

          <!-- BRAND -->

          <div class="ticket-brand">

            <div>

              <span class="brand-small">
                BUS
              </span>

              <h2>
                BOOKING
              </h2>

            </div>

            <div class="issued-badge">
              ISSUED
            </div>

          </div>

          <!-- NUMBER -->

          <div class="ticket-title">

            <span>
              TICKET NUMBER
            </span>

            <strong>
              {{
                selectedTicket.ticketNumber
              }}
            </strong>

          </div>

          <!-- ROUTE -->

          <div class="route-section">

            <div>

              <span>
                FROM
              </span>

              <strong>
                {{
                  selectedTicket.booking
                    ?.schedule?.route
                    ?.routeOrigin ?? '-'
                }}
              </strong>

            </div>

            <div class="route-arrow">
              →
            </div>

            <div>

              <span>
                TO
              </span>

              <strong>
                {{
                  selectedTicket.booking
                    ?.schedule?.route
                    ?.routeDestination ?? '-'
                }}
              </strong>

            </div>

          </div>

          <!-- INFORMATION -->

          <div class="ticket-info-grid">

            <!-- PASSENGER -->

            <div>
              <span>
                PASSENGER
              </span>

              <strong>
                {{
                  selectedTicket.booking
                    ?.customer?.customerName
                  ?? '-'
                }}
              </strong>
            </div>

            <!-- PHONE -->

            <div>
              <span>
                PHONE
              </span>

              <strong>
                {{
                  selectedTicket.booking
                    ?.customer
                    ?.customerNumberPhone
                  ?? '-'
                }}
              </strong>
            </div>

            <!-- DATE -->

            <div>
              <span>
                DATE
              </span>

              <strong>
                {{
                  selectedTicket.booking
                    ?.schedule?.departDate
                  ?? '-'
                }}
              </strong>
            </div>

            <!-- TIME -->

            <div>
              <span>
                DEPARTURE
              </span>

              <strong>
                {{
                  selectedTicket.booking
                    ?.schedule?.departTime
                  ?? '-'
                }}
              </strong>
            </div>

            <!-- BUS -->

            <div>
              <span>
                BUS
              </span>

              <strong>
                {{
                  selectedTicket.booking
                    ?.schedule?.bus?.busPlateNo
                  ?? '-'
                }}
              </strong>
            </div>

            <!-- BUS TYPE -->

            <div>
              <span>
                BUS TYPE
              </span>

              <strong>
                {{
                  selectedTicket.booking
                    ?.schedule?.bus?.busType
                  ?? '-'
                }}
              </strong>
            </div>

          </div>

          <!-- SEAT + PRICE -->

          <div class="important-info">

            <div>

              <span>
                SEAT
              </span>

              <strong class="seat-number">
                {{
                  selectedTicket.booking
                    ?.bookingSeatNo ?? '-'
                }}
              </strong>

            </div>

            <div>

              <span>
                PRICE
              </span>

              <strong class="ticket-price">
                ${{
                  money(
                    selectedTicket.booking
                      ?.schedule?.price,
                  )
                }}
              </strong>

            </div>

          </div>

          <!-- BOTTOM -->

          <div class="ticket-bottom">

            <!-- REAL QR CODE (scan it with a phone) -->

            <div class="qr-area">

              <div class="qr-box">

                <img
                  v-if="qrImage"
                  :src="qrImage"
                  alt="Ticket QR code"
                  style="width: 100%; height: 100%; display: block;"
                />

              </div>

              <div>

                <span>
                  QR CODE VALUE
                </span>

                <strong>
                  {{
                    selectedTicket.ticketQrCode
                  }}
                </strong>

              </div>

            </div>

            <!-- IDs -->

            <div class="reference-info">

              <div>
                <span>
                  Booking
                </span>

                <strong>
                  #{{
                    selectedTicket.booking
                      ?.bookingId
                  }}
                </strong>
              </div>

              <div>
                <span>
                  Schedule
                </span>

                <strong>
                  #{{
                    selectedTicket.booking
                      ?.schedule?.scheduleId
                  }}
                </strong>
              </div>

            </div>

          </div>

          <!-- FOOTER -->

          <div class="ticket-footer">
            Please present this ticket before boarding.
          </div>

        </div>

        <!-- BUTTONS -->

        <div class="modal-actions no-print">

          <button
            class="cancel-btn"
            @click="closeTicket"
          >
            Close
          </button>

          <button
            class="primary-btn"
            @click="printTicket()"
          >
            Print Ticket
          </button>

        </div>

      </div>

    </div>

  </div>
</template>

<style scoped>
.ticket-page {
  width: 100%;
}

/* =========================
   HEADER
========================= */

.page-header {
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
   ERROR
========================= */

.error-message {
  margin-bottom: 15px;
  padding: 10px 12px;
  border-radius: 5px;
  background: #fff1f1;
  color: #dc2626;
  font-size: 12px;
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

.ticket-number {
  color: #2451eb;
  font-weight: 600;
}

.passenger-name {
  color: #111827;
  font-weight: 500;
}

.price {
  color: #111827;
  font-weight: 600;
}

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

.status-badge {
  display: inline-block;
  padding: 4px 9px;
  border-radius: 12px;
  background: #ecfdf3;
  color: #15803d;
  font-size: 10px;
}

/* =========================
   ACTIONS
========================= */

.actions {
  display: flex;
  gap: 7px;
}

.view-btn,
.print-btn {
  padding: 6px 10px;
  border-radius: 4px;
  font-size: 11px;
  cursor: pointer;
}

.view-btn {
  border: 1px solid #d6dae4;
  background: white;
  color: #2451eb;
}

.print-btn {
  border: 1px solid #2451eb;
  background: #2451eb;
  color: white;
}

.empty {
  padding: 35px;
  text-align: center;
  color: #888f9c;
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

.ticket-modal {
  width: 720px;
  max-width: 100%;
  max-height: 94vh;
  overflow-y: auto;

  padding: 24px;

  border-radius: 8px;

  background: white;

  box-shadow:
    0 25px 60px rgba(0, 0, 0, 0.25);
}

.modal-top {
  display: flex;
  justify-content: space-between;
  margin-bottom: 18px;
}

.modal-top h2 {
  margin: 0;
  color: #111827;
  font-size: 20px;
}

.modal-top p {
  margin: 4px 0 0;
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
   TICKET
========================= */

.ticket-preview {
  overflow: hidden;

  border: 1px solid #dfe3ec;
  border-radius: 10px;

  background: white;
}

/* BRAND */

.ticket-brand {
  display: flex;
  justify-content: space-between;
  align-items: center;

  padding: 20px 24px;

  background: #090b67;
  color: white;
}

.brand-small {
  display: block;
  margin-bottom: 1px;
  font-size: 9px;
  letter-spacing: 4px;
}

.ticket-brand h2 {
  margin: 0;
  font-family: Georgia, serif;
  font-size: 25px;
  font-weight: 500;
}

.issued-badge {
  padding: 5px 10px;
  border: 1px solid rgba(255, 255, 255, 0.5);
  border-radius: 12px;
  font-size: 9px;
}

/* NUMBER */

.ticket-title {
  display: flex;
  justify-content: space-between;
  align-items: center;

  padding: 15px 24px;

  border-bottom: 1px dashed #dfe3ec;
}

.ticket-title span {
  color: #8a91a0;
  font-size: 9px;
}

.ticket-title strong {
  color: #2451eb;
  font-size: 17px;
}

/* ROUTE */

.route-section {
  display: grid;
  grid-template-columns: 1fr 50px 1fr;
  align-items: center;

  padding: 24px;

  border-bottom: 1px solid #edf0f4;
}

.route-section > div:not(.route-arrow) {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.route-section span {
  color: #8a91a0;
  font-size: 9px;
}

.route-section strong {
  color: #111827;
  font-size: 18px;
}

.route-section > div:last-child {
  text-align: right;
}

.route-arrow {
  color: #2451eb;
  text-align: center;
  font-size: 22px;
}

/* INFO */

.ticket-info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);

  border-bottom: 1px solid #edf0f4;
}

.ticket-info-grid > div {
  display: flex;
  flex-direction: column;
  gap: 5px;

  padding: 15px 18px;

  border-right: 1px solid #edf0f4;
  border-bottom: 1px solid #edf0f4;
}

.ticket-info-grid span {
  color: #8a91a0;
  font-size: 8px;
}

.ticket-info-grid strong {
  color: #111827;
  font-size: 11px;
}

/* IMPORTANT */

.important-info {
  display: grid;
  grid-template-columns: 1fr 1fr;

  border-bottom: 1px dashed #dfe3ec;
}

.important-info > div {
  display: flex;
  justify-content: space-between;
  align-items: center;

  padding: 18px 24px;
}

.important-info > div:first-child {
  border-right: 1px solid #edf0f4;
}

.important-info span {
  color: #8a91a0;
  font-size: 9px;
}

.seat-number {
  color: #2451eb;
  font-size: 25px;
}

.ticket-price {
  color: #15803d;
  font-size: 20px;
}

/* BOTTOM */

.ticket-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;

  gap: 20px;

  padding: 20px 24px;
}

.qr-area {
  display: flex;
  align-items: center;
  gap: 14px;
}

.qr-area > div:last-child {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.qr-area span {
  color: #8a91a0;
  font-size: 8px;
}

.qr-area strong {
  color: #111827;
  font-size: 10px;
}

/*
   This is only a visual QR representation.
   The real stored value is printed beside it.
*/

.qr-box {
  width: 62px;
  height: 62px;

  display: flex;
  align-items: center;
  justify-content: center;

  border: 1px solid #111827;

  background: white;
}

.qr-pattern {
  display: grid;
  grid-template-columns: repeat(3, 13px);
  grid-template-rows: repeat(3, 13px);
  gap: 3px;
}

.qr-pattern span {
  background: #111827;
}

.qr-pattern span:nth-child(2),
.qr-pattern span:nth-child(4),
.qr-pattern span:nth-child(6),
.qr-pattern span:nth-child(8) {
  background: white;
  border: 2px solid #111827;
}

.reference-info {
  min-width: 150px;
}

.reference-info > div {
  display: flex;
  justify-content: space-between;
  gap: 20px;

  padding: 5px 0;

  font-size: 9px;
}

.reference-info span {
  color: #8a91a0;
}

.reference-info strong {
  color: #111827;
}

/* FOOTER */

.ticket-footer {
  padding: 10px 20px;

  background: #f8f9fb;

  color: #777f8e;

  text-align: center;

  font-size: 9px;
}

/* =========================
   MODAL ACTIONS
========================= */

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 9px;
  margin-top: 18px;
}

.primary-btn,
.cancel-btn {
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

.cancel-btn {
  border: 1px solid #d6dae4;
  background: white;
  color: #374151;
}

/* =========================
   PRINT
========================= */

@media print {

  :global(body *) {
    visibility: hidden !important;
  }

  .ticket-preview,
  .ticket-preview * {
    visibility: visible !important;
  }

  .ticket-preview {
    position: fixed;

    top: 20px;
    left: 20px;
    right: 20px;

    width: auto;

    border: 1px solid #dfe3ec;

    box-shadow: none;
  }

  .no-print {
    display: none !important;
  }
}

/* =========================
   RESPONSIVE
========================= */

@media (max-width: 700px) {

  .ticket-info-grid {
    grid-template-columns: 1fr 1fr;
  }

  .ticket-bottom {
    flex-direction: column;
    align-items: flex-start;
  }

  .route-section strong {
    font-size: 14px;
  }
}
</style>
