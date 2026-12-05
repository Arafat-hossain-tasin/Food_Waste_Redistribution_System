package bd.khaodao;

record NewFoodRequest(
    String receiver,
    Long donationId,
    String category,
    double quantity,
    String status,
    String mode,
    Double dropLatitude,
    Double dropLongitude,
    String dropAddress,
    double fee,
    String feePayer
) {
}
