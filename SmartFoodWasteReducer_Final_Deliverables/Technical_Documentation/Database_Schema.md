# MongoDB Atlas Schema (`SmartFoodWasteDB`)

- **Users**: `username`, `email`, `fullName`, `phone`, `passwordHash` (PBKDF2WithHmacSHA256), `passwordSalt`, `role` (`Admin` | `User` | `Food Donor`), `accountStatus` (`ACTIVE` | `INACTIVE` | `SUSPENDED`), `createdAt`, `updatedAt`.
- **FoodItems**: `id`/`foodId` (`FOOD-XXXX`), `name`, `category`, `quantity`, `reservedQuantity`, `unit`, `purchaseDate`, `expiryDate`, `storageLocation`, `foodCondition`, `purchasePrice`, `notes`, `ownerUsername`, `status`, `icon`, `createdAt`, `updatedAt`.
- **Donations**: `donationId` (`DON-XXXX`), `foodItemId`, `foodName`, `donorUsername`, `donorName`, `donorContact`, `requestedBy`, `recipientName`, `donationQuantity`, `availableQuantity`, `unit`, `pickupLocation`, `notes`, `status` (`AVAILABLE`, `REQUESTED`, `ACCEPTED`, `COMPLETED`, `CANCELLED`, `REJECTED`), `donationDate`, `createdAt`, `updatedAt`, `completedAt`.
- **WasteRecords**: `wasteId` (`WST-XXXX`), `foodItemId`, `foodName`, `ownerUsername`, `wastedQuantity`, `unit`, `wasteReason`, `purchasePrice`, `estimatedLoss`, `notes`, `recordedAt`, `idempotencyKey`.
- **Recipes**: `recipeId` (`REC-XXXX`), `recipeName`, `description`, `category`, `ingredients[]`, `instructions[]`, `preparationTime`, `cookingTime`, `servings`, `difficulty`.
- **ShoppingLists**: `listId` (`SL-XXXX`), `ownerUsername`, `items[{itemId, ingredientName, quantity, unit, purchased, sourceRecipeId, addedAt, updatedAt}]`.
- **UserSettings**: `ownerUsername`, `darkTheme`, `notificationsEnabled`, `expiryNotifications`, `donationNotifications`, `recipeNotifications`, `shoppingNotifications`, `dateFormat`, `timeFormat`, `preferredUnit`, `autoRefreshDashboard`.
- **counters**: `_id` (`food_id`, `donation_id`, `waste_id`, `shopping_list_id`), `seq`.
