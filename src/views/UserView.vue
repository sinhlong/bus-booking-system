<script setup lang="ts">
import { API_URL, isAdmin, readApiError } from '@/config/api'
import { computed, onMounted, ref } from 'vue'

const canDelete = isAdmin()

type User = {
  userId: number
  firstName: string
  lastName: string
  username: string
  role: string
}

type UserForm = {
  userId: number
  firstName: string
  lastName: string
  username: string
  password: string
  role: string
}

const users = ref<User[]>([])
const search = ref('')
const errorMessage = ref('')

const currentUsername = localStorage.getItem('username')

const showModal = ref(false)
const isEditing = ref(false)

const showDeleteModal = ref(false)
const userToDelete = ref<User | null>(null)

const userForm = ref<UserForm>({
  userId: 0,
  firstName: '',
  lastName: '',
  username: '',
  password: '',
  role: '',
})

/* =========================
   SEARCH
========================= */

const filteredUsers = computed(() => {
  const keyword = search.value.toLowerCase()

  return users.value.filter((user) => {
    return (
      user.firstName.toLowerCase().includes(keyword) ||
      user.lastName.toLowerCase().includes(keyword) ||
      user.username.toLowerCase().includes(keyword) ||
      user.role.toLowerCase().includes(keyword)
    )
  })
})

/* =========================
   LOAD
========================= */

const loadUsers = async () => {
  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/user`,
      {
        headers: {
          Authorization: `Bearer ${token}`,
        },
      },
    )

    if (!response.ok) {
      errorMessage.value =
        response.status === 403
          ? 'You do not have permission to access users'
          : 'Failed to load users'

      return
    }

    users.value = await response.json()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

/* =========================
   ADD
========================= */

const openCreateModal = () => {
  isEditing.value = false

  userForm.value = {
    userId: 0,
    firstName: '',
    lastName: '',
    username: '',
    password: '',
    role: '',
  }

  showModal.value = true
}

/* =========================
   EDIT
========================= */

const openEditModal = (user: User) => {
  isEditing.value = true

  userForm.value = {
    userId: user.userId,
    firstName: user.firstName,
    lastName: user.lastName,
    username: user.username,

    // GET /api/user does not return password
    password: '',

    role: user.role,
  }

  showModal.value = true
}

const closeModal = () => {
  showModal.value = false
}

/* =========================
   SAVE
========================= */

const saveUser = async () => {
  errorMessage.value = ''

  // New user: password required. Edit: leave empty to keep the old password.
  if (!isEditing.value && !userForm.value.password.trim()) {
    errorMessage.value = 'Password is required'
    return
  }

  try {
    const token = localStorage.getItem('token')

    const url = isEditing.value
      ? `${API_URL}/api/user/${userForm.value.userId}`
      : `${API_URL}/api/user`

    const response = await fetch(url, {
      method: isEditing.value ? 'PUT' : 'POST',

      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
      },

      body: JSON.stringify(
        isEditing.value
          ? userForm.value
          : { ...userForm.value, userId: undefined },
      ),
    })

    if (!response.ok) {
      errorMessage.value = await readApiError(
        response,
        isEditing.value ? 'Failed to update user' : 'Failed to create user',
      )
      return
    }

    closeModal()

    await loadUsers()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

/* =========================
   DELETE
========================= */

const requestDeleteUser = (user: User) => {
  if (user.username === currentUsername) {
    errorMessage.value =
      'You cannot delete the account you are currently using'
    return
  }

  userToDelete.value = user
  showDeleteModal.value = true
}

const closeDeleteModal = () => {
  userToDelete.value = null
  showDeleteModal.value = false
}

const deleteUser = async () => {
  if (!userToDelete.value) return

  errorMessage.value = ''

  try {
    const token = localStorage.getItem('token')

    const response = await fetch(
      `${API_URL}/api/user/${userToDelete.value.userId}`,
      {
        method: 'DELETE',

        headers: {
          Authorization: `Bearer ${token}`,
        },
      },
    )

    if (!response.ok) {
      closeDeleteModal()
      errorMessage.value = await readApiError(response, 'Failed to delete user')
      return
    }

    closeDeleteModal()

    await loadUsers()
  } catch {
    errorMessage.value = 'Cannot connect to server'
  }
}

/* =========================
   ROLE STYLE
========================= */

const roleClass = (role: string) => {
  return role.toLowerCase()
}

onMounted(loadUsers)
</script>

<template>
  <div class="user-page">

    <!-- HEADER -->

    <div class="page-header">

      <div>
        <h1>Users</h1>

        <p>
          Manage system users and access roles
        </p>
      </div>

      <button
        class="primary-btn"
        @click="openCreateModal"
      >
        + Add User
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
          placeholder="Search users..."
        />

        <span>
          {{ filteredUsers.length }} users
        </span>

      </div>

      <div class="table-wrapper">

        <table>

          <thead>
          <tr>
            <th>ID</th>
            <th>Full Name</th>
            <th>Username</th>
            <th>Role</th>
            <th>Actions</th>
          </tr>
          </thead>

          <tbody>

          <tr
            v-for="user in filteredUsers"
            :key="user.userId"
          >

            <td>
              #{{ user.userId }}
            </td>

            <td class="full-name">
              {{ user.firstName }}
              {{ user.lastName }}
            </td>

            <td>
              {{ user.username }}

              <span
                v-if="user.username === currentUsername"
                class="you-badge"
              >
                  You
                </span>
            </td>

            <td>

                <span
                  class="role-badge"
                  :class="roleClass(user.role)"
                >
                  {{ user.role }}
                </span>

            </td>

            <td>

              <div class="actions">

                <button
                  class="edit-btn"
                  @click="openEditModal(user)"
                >
                  Edit
                </button>

                <button
                  v-if="canDelete"
                  class="delete-btn"
                  :disabled="user.username === currentUsername"
                  @click="requestDeleteUser(user)"
                >
                  Delete
                </button>

              </div>

            </td>

          </tr>

          <tr v-if="filteredUsers.length === 0">

            <td
              colspan="5"
              class="empty"
            >
              No users found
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
              {{
                isEditing
                  ? 'Edit User'
                  : 'Add User'
              }}
            </h2>

            <p>
              {{
                isEditing
                  ? 'Update account information'
                  : 'Create a new system account'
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

        <form @submit.prevent="saveUser">

          <div v-if="errorMessage" class="error-message modal-error">
            {{ errorMessage }}
          </div>

          <div class="form-grid">

            <!-- USER ID -->

            <div v-if="isEditing" class="form-group">

              <label>User ID</label>

              <input
                v-model.number="userForm.userId"
                type="number"
                disabled
              />

            </div>

            <!-- USERNAME -->

            <div class="form-group">

              <label>Username</label>

              <input
                v-model="userForm.username"
                type="text"
                placeholder="Username"
                required
              />

            </div>

            <!-- FIRST NAME -->

            <div class="form-group">

              <label>First Name</label>

              <input
                v-model="userForm.firstName"
                type="text"
                placeholder="First name"
                required
              />

            </div>

            <!-- LAST NAME -->

            <div class="form-group">

              <label>Last Name</label>

              <input
                v-model="userForm.lastName"
                type="text"
                placeholder="Last name"
                required
              />

            </div>

            <!-- ROLE -->

            <div class="form-group">

              <label>Role</label>

              <select
                v-model="userForm.role"
                required
              >

                <option
                  value=""
                  disabled
                >
                  Select role
                </option>

                <option value="ADMIN">
                  ADMIN
                </option>

                <option value="STAFF">
                  STAFF
                </option>

              </select>

            </div>

            <!-- PASSWORD -->

            <div class="form-group">

              <label>
                {{ isEditing ? 'Password' : 'Password' }}
              </label>

              <input
                v-model="userForm.password"
                type="password"
                :placeholder="
                  isEditing
                    ? 'Leave empty to keep the current password'
                    : 'At least 6 characters'
                "
                :required="!isEditing"
              />

            </div>

          </div>

          <div
            v-if="isEditing"
            class="password-note"
          >
            Password is not returned by the API for security.
            Leave it empty to keep the current password, or type a new one to change it.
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
                  : 'Add User'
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
          Delete User?
        </h2>

        <p>
          Are you sure you want to delete
          <strong>
            {{ userToDelete?.username }}
          </strong>?
        </p>

        <div class="user-info">
          {{ userToDelete?.firstName }}
          {{ userToDelete?.lastName }}
          ·
          {{ userToDelete?.role }}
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
            @click="deleteUser"
          >
            Delete User
          </button>

        </div>

      </div>

    </div>

  </div>
</template>

<style scoped>
.user-page {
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

.full-name {
  color: #111827;

  font-weight: 500;
}

/* ROLE */

.role-badge {
  display: inline-block;

  padding: 4px 9px;

  border-radius: 12px;

  font-size: 11px;
  font-weight: 600;
}

.role-badge.admin {
  background: #eef2ff;

  color: #4338ca;
}

.role-badge.staff {
  background: #ecfdf3;

  color: #15803d;
}

.you-badge {
  margin-left: 6px;

  padding: 2px 6px;

  border-radius: 10px;

  background: #eef2ff;

  color: #2451eb;

  font-size: 9px;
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

.delete-btn:hover:not(:disabled) {
  background: #fee2e2;
}

.delete-btn:disabled {
  opacity: 0.4;

  cursor: not-allowed;
}

/* EMPTY / ERROR */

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

.password-note {
  margin-top: 14px;

  padding: 10px 12px;

  border-radius: 5px;

  background: #f8f9fb;

  color: #747b89;

  font-size: 11px;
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

.user-info {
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
