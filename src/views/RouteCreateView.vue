<script setup lang="ts">
import { API_URL, readApiError } from '@/config/api'
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

type Bus = {
  busId: number
  busPlateNo: string
  busType: string
  busStatus: string
}

type Driver = {
  driverId: number
  driverName: string
}

const router = useRouter()

const buses = ref<Bus[]>([])
const drivers = ref<Driver[]>([])

const currentStep = ref(1)
const errorMessage = ref('')
const creating = ref(false)

const routeForm = ref({
  routeId: 0,
  routeOrigin: '',
  routeDestination: '',
  routeDistance: 0,
})

const scheduleForm = ref({
  scheduleId: 0,
  departDate: '',
  departTime: '',
  arriveTime: '',
  price: 0,
})

const assignmentForm = ref({
  busId: 0,
  driverId: 0,
})

const selectedBus = computed(() =>
  buses.value.find(
    (bus) =>
      bus.busId === assignmentForm.value.busId,
  ),
)

const selectedDriver = computed(() =>
  drivers.value.find(
    (driver) =>
      driver.driverId === assignmentForm.value.driverId,
  ),
)

const authHeaders = () => ({
  Authorization:
    `Bearer ${localStorage.getItem('token')}`,
})

const loadData = async () => {
  try {
    const [busResponse, driverResponse] =
      await Promise.all([
        fetch(
          `${API_URL}/api/bus`,
          { headers: authHeaders() },
        ),

        fetch(
          `${API_URL}/api/driver`,
          { headers: authHeaders() },
        ),
      ])

    if (busResponse.ok) {
      buses.value =
        await busResponse.json()
    }

    if (driverResponse.ok) {
      drivers.value =
        await driverResponse.json()
    }
  } catch {
    errorMessage.value =
      'Failed to load buses or drivers'
  }
}

const nextStep = () => {
  errorMessage.value = ''

  if (currentStep.value === 1) {
    if (
      !routeForm.value.routeOrigin ||
      !routeForm.value.routeDestination ||
      routeForm.value.routeDistance <= 0
    ) {
      errorMessage.value =
        'Complete all route information'
      return
    }
  }

  if (currentStep.value === 2) {
    if (
      !scheduleForm.value.departDate ||
      !scheduleForm.value.departTime ||
      !scheduleForm.value.arriveTime ||
      scheduleForm.value.price <= 0
    ) {
      errorMessage.value =
        'Complete all schedule information'
      return
    }
  }

  if (currentStep.value === 3) {
    if (
      assignmentForm.value.busId <= 0 ||
      assignmentForm.value.driverId <= 0
    ) {
      errorMessage.value =
        'Select a bus and driver'
      return
    }
  }

  currentStep.value++
}

const previousStep = () => {
  errorMessage.value = ''

  if (currentStep.value > 1) {
    currentStep.value--
  }
}

const createRoute = async () => {
  creating.value = true
  errorMessage.value = ''

  const token =
    localStorage.getItem('token')

  try {
    const routeResponse = await fetch(
      `${API_URL}/api/route`,
      {
        method: 'POST',

        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },

        // no routeId: the database makes it
        body: JSON.stringify({ ...routeForm.value, routeId: undefined }),
      },
    )

    if (!routeResponse.ok) {
      errorMessage.value =
        await readApiError(routeResponse, 'Failed to create route')
      return
    }

    const createdRoute = await routeResponse.json()
    const newRouteId: number = createdRoute.routeId

    const scheduleResponse = await fetch(
      `${API_URL}/api/schedule`,
      {
        method: 'POST',

        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },

        body: JSON.stringify({
          route: {
            routeId: newRouteId,
          },

          bus: {
            busId:
            assignmentForm.value.busId,
          },

          driver: {
            driverId:
            assignmentForm.value.driverId,
          },

          departDate:
          scheduleForm.value.departDate,

          departTime:
          scheduleForm.value.departTime,

          arriveTime:
          scheduleForm.value.arriveTime,

          price:
          scheduleForm.value.price,
        }),
      },
    )

    if (!scheduleResponse.ok) {
      const scheduleError = await readApiError(
        scheduleResponse,
        'Schedule creation failed',
      )

      // undo the route we just created
      await fetch(
        `${API_URL}/api/route/${newRouteId}`,
        {
          method: 'DELETE',

          headers: {
            Authorization:
              `Bearer ${token}`,
          },
        },
      )

      errorMessage.value = scheduleError
      return
    }

    router.push('/dashboard/routes')
  } catch {
    errorMessage.value =
      'Cannot connect to server'
  } finally {
    creating.value = false
  }
}

const cancel = () => {
  router.push('/dashboard/routes')
}

onMounted(loadData)
</script>

<template>
  <div class="create-page">

    <div class="create-header">

      <div class="title-area">

        <button
          class="back-btn"
          @click="cancel"
        >
          ←
        </button>

        <div>
          <h1>Create Route</h1>

          <p>
            Create a route and its first schedule
          </p>
        </div>

      </div>

    </div>

    <!-- STEPS -->

    <div class="steps-card">

      <div
        class="step"
        :class="{ active: currentStep >= 1 }"
      >
        <span>1</span>
        Route
      </div>

      <div class="line"></div>

      <div
        class="step"
        :class="{ active: currentStep >= 2 }"
      >
        <span>2</span>
        Schedule
      </div>

      <div class="line"></div>

      <div
        class="step"
        :class="{ active: currentStep >= 3 }"
      >
        <span>3</span>
        Assignment
      </div>

      <div class="line"></div>

      <div
        class="step"
        :class="{ active: currentStep >= 4 }"
      >
        <span>4</span>
        Confirmation
      </div>

    </div>

    <div
      v-if="errorMessage"
      class="error"
    >
      {{ errorMessage }}
    </div>

    <!-- CONTENT -->

    <div class="form-card">

      <!-- STEP 1 -->

      <template v-if="currentStep === 1">

        <h2>Route details</h2>

        <div class="form-grid">

          <div class="form-group">
            <label>Distance (km)</label>

            <input
              v-model.number="routeForm.routeDistance"
              type="number"
              step="0.1"
            />
          </div>

          <div class="form-group">
            <label>Starting location</label>

            <input
              v-model="routeForm.routeOrigin"
              placeholder="Phnom Penh"
            />
          </div>

          <div class="form-group">
            <label>Destination location</label>

            <input
              v-model="routeForm.routeDestination"
              placeholder="Siem Reap"
            />
          </div>

        </div>

      </template>

      <!-- STEP 2 -->

      <template v-if="currentStep === 2">

        <h2>Schedule</h2>

        <div class="form-grid">

          <div class="form-group">
            <label>Departure date</label>

            <input
              v-model="scheduleForm.departDate"
              type="date"
            />
          </div>

          <div class="form-group">
            <label>Departure time</label>

            <input
              v-model="scheduleForm.departTime"
              type="time"
            />
          </div>

          <div class="form-group">
            <label>Arrival time</label>

            <input
              v-model="scheduleForm.arriveTime"
              type="time"
            />
          </div>

          <div class="form-group full">
            <label>Ticket price ($)</label>

            <input
              v-model.number="scheduleForm.price"
              type="number"
              step="0.01"
            />
          </div>

        </div>

      </template>

      <!-- STEP 3 -->

      <template v-if="currentStep === 3">

        <h2>Bus and driver</h2>

        <div class="form-grid">

          <div class="form-group">

            <label>Bus</label>

            <select
              v-model.number="assignmentForm.busId"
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
                -
                {{ bus.busType }}
                ({{ bus.busStatus }})
              </option>

            </select>

          </div>

          <div class="form-group">

            <label>Driver</label>

            <select
              v-model.number="assignmentForm.driverId"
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

        </div>

      </template>

      <!-- STEP 4 -->

      <template v-if="currentStep === 4">

        <h2>General information</h2>

        <div class="review-title">
          {{ routeForm.routeOrigin }}
          →
          {{ routeForm.routeDestination }}
        </div>

        <div class="review-grid">

          <div>
            <span>Distance</span>
            <strong>
              {{ routeForm.routeDistance }} km
            </strong>
          </div>

          <div>
            <span>Date</span>
            <strong>
              {{ scheduleForm.departDate }}
            </strong>
          </div>

          <div>
            <span>Departure</span>
            <strong>
              {{ scheduleForm.departTime }}
            </strong>
          </div>

          <div>
            <span>Arrival</span>
            <strong>
              {{ scheduleForm.arriveTime }}
            </strong>
          </div>

          <div>
            <span>Bus</span>
            <strong>
              {{ selectedBus?.busPlateNo }}
            </strong>
          </div>

          <div>
            <span>Driver</span>
            <strong>
              {{ selectedDriver?.driverName }}
            </strong>
          </div>

          <div>
            <span>Price</span>
            <strong>
              ${{ Number(scheduleForm.price).toFixed(2) }}
            </strong>
          </div>

        </div>

      </template>

    </div>

    <!-- FOOTER -->

    <div class="footer">

      <button
        v-if="currentStep > 1"
        class="secondary-btn"
        @click="previousStep"
      >
        ← Back
      </button>

      <button
        v-else
        class="secondary-btn"
        @click="cancel"
      >
        Cancel
      </button>

      <button
        v-if="currentStep < 4"
        class="primary-btn"
        @click="nextStep"
      >
        Next →
      </button>

      <button
        v-else
        class="primary-btn"
        :disabled="creating"
        @click="createRoute"
      >
        {{
          creating
            ? 'Creating...'
            : 'Create Route'
        }}
      </button>

    </div>

  </div>
</template>

<style scoped>
.create-page {
  width: 100%;
}

.create-header {
  margin-bottom: 18px;
}

.title-area {
  display: flex;
  align-items: flex-start;

  gap: 12px;
}

.title-area h1 {
  margin: 0;

  font-size: 26px;
}

.title-area p {
  margin: 5px 0 0;

  color: #747b89;

  font-size: 12px;
}

.back-btn {
  width: 32px;
  height: 32px;

  border: 1px solid #d6dae4;
  border-radius: 5px;

  background: white;

  cursor: pointer;
}

.steps-card {
  display: flex;
  align-items: center;

  margin-bottom: 15px;

  padding: 16px 20px;

  border: 1px solid #e5e7eb;

  background: white;
}

.step {
  display: flex;
  align-items: center;

  gap: 7px;

  color: #9aa0ad;

  font-size: 11px;
}

.step span {
  width: 22px;
  height: 22px;

  display: flex;
  align-items: center;
  justify-content: center;

  border-radius: 50%;

  background: #e5e7eb;

  font-size: 10px;
}

.step.active {
  color: #2451eb;
}

.step.active span {
  background: #2451eb;

  color: white;
}

.line {
  flex: 1;

  height: 1px;

  margin: 0 14px;

  background: #dfe2e8;
}

.form-card {
  min-height: 330px;

  padding: 24px;

  border: 1px solid #e5e7eb;

  background: white;
}

.form-card h2 {
  margin: 0 0 22px;

  font-size: 15px;
}

.form-grid {
  display: grid;

  grid-template-columns: 1fr 1fr;

  gap: 20px;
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

  outline: none;

  background: white;

  font-size: 13px;
}

.form-group input:focus,
.form-group select:focus {
  border-color: #2451eb;
}

.full {
  grid-column: 1 / -1;
}

.review-title {
  margin-bottom: 20px;

  padding: 17px;

  border-radius: 5px;

  background: #090b67;

  color: white;

  font-size: 18px;
  font-weight: 600;
}

.review-grid {
  display: grid;

  grid-template-columns:
    repeat(3, 1fr);

  gap: 12px;
}

.review-grid div {
  display: flex;
  flex-direction: column;

  gap: 5px;

  padding: 13px;

  border: 1px solid #e5e7eb;
}

.review-grid span {
  color: #888f9c;

  font-size: 10px;
}

.review-grid strong {
  font-size: 12px;
}

.footer {
  display: flex;
  justify-content: space-between;

  padding: 16px 0;
}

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

.secondary-btn {
  border: 1px solid #d6dae4;

  background: white;

  color: #374151;
}

.primary-btn:disabled {
  opacity: 0.6;
}

.error {
  margin-bottom: 15px;

  padding: 10px;

  background: #fff1f1;

  color: #dc2626;

  font-size: 12px;
}

@media (max-width: 700px) {
  .form-grid,
  .review-grid {
    grid-template-columns: 1fr;
  }

  .steps-card {
    overflow-x: auto;
  }

  .line {
    min-width: 20px;
  }
}
</style>
