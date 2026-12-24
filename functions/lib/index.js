"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.postBalancedJournalEntry = exports.reversePaymentWithOffset = exports.recordVerifiedPayment = exports.setUserRoleAndStatus = exports.syncOwnCustomClaims = void 0;
const app_1 = require("firebase-admin/app");
const authAdmin_1 = require("./authAdmin");
Object.defineProperty(exports, "syncOwnCustomClaims", { enumerable: true, get: function () { return authAdmin_1.syncOwnCustomClaims; } });
Object.defineProperty(exports, "setUserRoleAndStatus", { enumerable: true, get: function () { return authAdmin_1.setUserRoleAndStatus; } });
const financeEngine_1 = require("./financeEngine");
Object.defineProperty(exports, "recordVerifiedPayment", { enumerable: true, get: function () { return financeEngine_1.recordVerifiedPayment; } });
Object.defineProperty(exports, "reversePaymentWithOffset", { enumerable: true, get: function () { return financeEngine_1.reversePaymentWithOffset; } });
Object.defineProperty(exports, "postBalancedJournalEntry", { enumerable: true, get: function () { return financeEngine_1.postBalancedJournalEntry; } });
(0, app_1.initializeApp)();
//# sourceMappingURL=index.js.map