package com.marketplace.user.rest;

import com.marketplace.user.ejb.AdminStatsBean;
import com.marketplace.user.ejb.UserServiceBean;
import com.marketplace.user.entity.User;

import javax.ejb.EJB;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Path("/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UserResource {

    @EJB
    private UserServiceBean userService;

    @EJB
    private AdminStatsBean adminStats;

    // POST /api/users/register/customer
    @POST
    @Path("/register/customer")
    public Response registerCustomer(Map<String, Object> body) {
        try {
            String username = (String) body.get("username");
            String password = (String) body.get("password");
            double balance = body.containsKey("initialBalance")
                ? ((Number) body.get("initialBalance")).doubleValue() : 0.0;
            User user = userService.registerCustomer(username, password, balance);
            return Response.status(201).entity(toMap(user)).build();
        } catch (IllegalArgumentException e) {
            return errorResponse(400, e.getMessage());
        }
    }

    // POST /api/users/register/provider
    @POST
    @Path("/register/provider")
    public Response registerProvider(Map<String, Object> body) {
        try {
            String username = (String) body.get("username");
            String password = (String) body.get("password");
            String professionType = (String) body.get("professionType");
            User user = userService.registerProvider(username, password, professionType);
            return Response.status(201).entity(toMap(user)).build();
        } catch (IllegalArgumentException e) {
            return errorResponse(400, e.getMessage());
        }
    }

    // POST /api/users/login
    @POST
    @Path("/login")
    public Response login(Map<String, Object> body) {
        try {
            String username = (String) body.get("username");
            String password = (String) body.get("password");
            User user = userService.login(username, password);
            return Response.ok(toMap(user)).build();
        } catch (IllegalArgumentException e) {
            return errorResponse(401, e.getMessage());
        }
    }

    // GET /api/users/{id}
    @GET
    @Path("/{id}")
    public Response getUser(@PathParam("id") Long id) {
        User user = userService.findById(id);
        if (user == null) return errorResponse(404, "User not found");
        return Response.ok(toMap(user)).build();
    }

    // GET /api/users — Admin: all users
    @GET
    public Response getAllUsers() {
        List<Map<String, Object>> users = userService.findAllUsers()
            .stream().map(this::toMap).collect(Collectors.toList());
        return Response.ok(users).build();
    }

    // POST /api/users/{id}/wallet/add
    @POST
    @Path("/{id}/wallet/add")
    public Response addFunds(@PathParam("id") Long id, Map<String, Object> body) {
        try {
            double amount = ((Number) body.get("amount")).doubleValue();
            User user = userService.addFunds(id, amount);
            return Response.ok(toMap(user)).build();
        } catch (IllegalArgumentException e) {
            return errorResponse(400, e.getMessage());
        }
    }

    // GET /api/users/{id}/wallet
    @GET
    @Path("/{id}/wallet")
    public Response getWallet(@PathParam("id") Long id) {
        User user = userService.findById(id);
        if (user == null) return errorResponse(404, "User not found");
        if (!"CUSTOMER".equals(user.getRole())) return errorResponse(400, "Only customers have wallets");
        Map<String, Object> resp = new HashMap<>();
        resp.put("customerId", user.getId());
        resp.put("username", user.getUsername());
        resp.put("walletBalance", user.getWalletBalance());
        return Response.ok(resp).build();
    }

    // POST /api/users/{id}/wallet/deduct — called internally by booking-service
    @POST
    @Path("/{id}/wallet/deduct")
    public Response deductFunds(@PathParam("id") Long id, Map<String, Object> body) {
        try {
            double amount = ((Number) body.get("amount")).doubleValue();
            User user = userService.deductFunds(id, amount);
            return Response.ok(toMap(user)).build();
        } catch (IllegalArgumentException e) {
            return errorResponse(400, e.getMessage());
        }
    }

    // POST /api/users/{id}/wallet/refund — called internally by booking-service on rollback
    @POST
    @Path("/{id}/wallet/refund")
    public Response refundFunds(@PathParam("id") Long id, Map<String, Object> body) {
        try {
            double amount = ((Number) body.get("amount")).doubleValue();
            User user = userService.refundFunds(id, amount);
            return Response.ok(toMap(user)).build();
        } catch (IllegalArgumentException e) {
            return errorResponse(400, e.getMessage());
        }
    }

    // GET /api/users/admin/stats — powered by Singleton EJB
    @GET
    @Path("/admin/stats")
    public Response getAdminStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", adminStats.getTotalUserCount());
        stats.put("customers", adminStats.getCustomerCount());
        stats.put("providers", adminStats.getProviderCount());
        return Response.ok(stats).build();
    }

    private Map<String, Object> toMap(User user) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", user.getId());
        m.put("username", user.getUsername());
        m.put("role", user.getRole());
        m.put("professionType", user.getProfessionType());
        m.put("walletBalance", user.getWalletBalance());
        return m;
    }

    private Response errorResponse(int status, String message) {
        Map<String, String> err = new HashMap<>();
        err.put("error", message);
        return Response.status(status).entity(err).build();
    }
}
