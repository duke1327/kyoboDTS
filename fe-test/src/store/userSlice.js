import { createSlice, createAsyncThunk } from "@reduxjs/toolkit";
import apiClient from "../api/apiClient";

// 모든 요청은 apiClient 로 보낸다: 주소(baseURL)·토큰·401 자동 갱신을 apiClient 가 맡는다

export const fetchUser = createAsyncThunk("user/fetchUser", async () => {
    const response = await apiClient.get("/user/list");
    return response.data;
});

export const addUser = createAsyncThunk(
    "user/addUser",
    async ({ name, email, agreed }) => {
        await apiClient.post("/user/add", { name, email, agreed });
        const usersResponse = await apiClient.get("/user/list");
        return usersResponse.data;
    },
);

export const updateUser = createAsyncThunk(
    "user/updateUser",
    async ({ id, name, email }) => {
        await apiClient.put(`/user/${id}`, { name, email });
        const usersResponse = await apiClient.get("/user/list");
        return usersResponse.data;
    }
);

export const deleteUser = createAsyncThunk(
    "user/deleteUser",
    async (id) => {
        await apiClient.delete(`/user/${id}`);
        const usersResponse = await apiClient.get("/user/list");
        return usersResponse.data;
    }
);

const userSlice = createSlice({
    name: "user",
    initialState: {
        users: [],
    },
    reducers: {},
    extraReducers: (builder) => {
        builder
            .addCase(fetchUser.fulfilled, (state, action) => {
                state.users = action.payload;
            })
            .addCase(addUser.fulfilled, (state, action) => {
                state.users = action.payload;
            })
            .addCase(updateUser.fulfilled, (state, action) => {
                state.users = action.payload;
            })
            .addCase(deleteUser.fulfilled, (state, action) => {
                state.users = action.payload;
            });
    },
});

export default userSlice.reducer;
