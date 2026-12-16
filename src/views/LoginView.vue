<script setup lang="ts">
import { API_URL } from '@/config/api'
import { ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

const username = ref('')
const password = ref('')
const errorMessage = ref('')
const loading = ref(false)

const login = async () => {
  errorMessage.value = ''
  loading.value = true

  try {
    const response = await fetch(
      `${API_URL}/api/auth/login`,
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          username: username.value,
          password: password.value,
        }),
      },
    )

    if (!response.ok) {
      errorMessage.value = 'Invalid username or password'
      return
    }

    const data = await response.json()

    localStorage.setItem('token', data.token)
    localStorage.setItem('username', data.username)
    localStorage.setItem('role', data.role)

    await router.push('/dashboard')
  } catch {
    errorMessage.value = 'Cannot connect to server'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">

    <div class="overlay"></div>

    <div class="brand">
      <span>BUS</span>
      <strong>BOOKING</strong>
    </div>

    <div class="login-card">

      <div class="login-header">
        <h1>Log in</h1>
        <p>Welcome back to Bus Booking Management</p>
      </div>

      <form @submit.prevent="login">

        <div class="form-group">
          <label>Username</label>

          <input
            v-model="username"
            type="text"
            placeholder="Enter your username"
            autocomplete="username"
            required
          />
        </div>

        <div class="form-group">
          <label>Password</label>

          <input
            v-model="password"
            type="password"
            placeholder="Enter your password"
            autocomplete="current-password"
            required
          />
        </div>

        <p
          v-if="errorMessage"
          class="error-message"
        >
          {{ errorMessage }}
        </p>

        <button
          type="submit"
          class="login-button"
          :disabled="loading"
        >
          {{ loading ? 'Signing in...' : 'Sign in' }}
        </button>

      </form>

    </div>

    <p class="copyright">
      © 2026 Bus Booking Management System
    </p>

  </div>
</template>

<style scoped>
.login-page {
  position: relative;

  min-height: 100vh;

  display: flex;
  align-items: center;
  justify-content: center;

  background:
    linear-gradient(
      rgba(7, 12, 61, 0.5),
      rgba(7, 12, 61, 0.65)
    ),
    url('/image/bus-login.jpg');

  background-size: cover;
  background-position: center;

  font-family:
    Inter,
    Arial,
    Helvetica,
    sans-serif;
}

.overlay {
  position: absolute;
  inset: 0;

  background:
    linear-gradient(
      120deg,
      rgba(8, 10, 76, 0.35),
      rgba(12, 28, 84, 0.05)
    );
}

.brand {
  position: absolute;
  top: 55px;
  left: 50%;

  z-index: 2;

  transform: translateX(-50%);

  display: flex;
  flex-direction: column;
  align-items: center;

  color: white;
}

.brand span {
  font-size: 11px;
  letter-spacing: 5px;
  color: #d6dcff;
}

.brand strong {
  margin-top: 5px;

  font-family: Georgia, serif;
  font-size: 30px;
  font-weight: 500;
  letter-spacing: 2px;
}

.login-card {
  position: relative;
  z-index: 2;

  width: 390px;

  padding: 34px;

  background: white;

  border-radius: 10px;

  box-shadow:
    0 22px 55px rgba(0, 0, 0, 0.25);
}

.login-header {
  margin-bottom: 27px;
}

.login-header h1 {
  margin: 0;

  color: #111827;

  font-size: 27px;
  font-weight: 600;
}

.login-header p {
  margin: 7px 0 0;

  color: #777f8e;

  font-size: 13px;
}

.form-group {
  margin-bottom: 19px;
}

.form-group label {
  display: block;

  margin-bottom: 7px;

  color: #303645;

  font-size: 13px;
  font-weight: 500;
}

.form-group input {
  width: 100%;

  padding: 12px 13px;

  border: 1px solid #d7dae2;
  border-radius: 6px;

  outline: none;

  font-size: 14px;
}

.form-group input:focus {
  border-color: #2451eb;

  box-shadow:
    0 0 0 3px rgba(36, 81, 235, 0.08);
}

.login-button {
  width: 100%;

  margin-top: 5px;

  padding: 12px;

  border: none;
  border-radius: 6px;

  background: #2451eb;
  color: white;

  font-size: 14px;
  font-weight: 500;

  cursor: pointer;
}

.login-button:hover {
  background: #173ecb;
}

.login-button:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.error-message {
  margin: -4px 0 14px;

  padding: 10px;

  border-radius: 5px;

  background: #fff1f1;
  color: #dc2626;

  font-size: 13px;
  text-align: center;
}

.copyright {
  position: absolute;
  bottom: 25px;

  z-index: 2;

  margin: 0;

  color: rgba(255, 255, 255, 0.8);

  font-size: 12px;
}

@media (max-width: 500px) {
  .login-card {
    width: calc(100% - 35px);
    padding: 28px;
  }
}
</style>
