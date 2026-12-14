package com.smartbite.dto;

public final class Dtos {
    private Dtos() {}

    public record Login(String email, String password) {}

    public record RegularRegister(String fullName, String email, String phone, String password,
                                  String confirmPassword, String address) {}

    public record FitnessRegister(String fullName, String email, String phone, String password,
                                  String confirmPassword, String address, Integer age, Double heightCm,
                                  Double weightKg, String gender, String activity, String goal,
                                  String preference, String allergies) {}

    public record ProfileUpdate(Integer age, Double heightCm, Double weightKg, String gender, String activity,
                                String goal, String preference, String allergies, Integer calorieTarget,
                                Integer proteinTarget, Integer carbTarget, Integer fatTarget) {}

    public record CartAdd(Long foodId, Integer quantity) {}
    public record CartSet(Integer quantity) {}
    public record PlaceOrder(String address, String paymentMethod, String coupon) {}
    public record StatusUpdate(String status) {}

    public record FoodRequest(String name, Long restaurantId, Long categoryId, String description, String emoji,
                              Double price, String ingredients, Double calories, Double protein, Double carbs,
                              Double fat, String allergens, String foodType, Boolean available) {}
}
