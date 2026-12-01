import { test, expect } from '@playwright/test';

test.describe('E2E: Claims Adjudication & Monthly Billing Management', () => {

  test.beforeEach(async ({ page }) => {
    await page.goto('/admin/login');
    await page.locator('input[type="email"]').fill('admin_e2e@insureflow.com');
    await page.locator('input[type="password"]').fill('Password123!');
    await page.locator('button[type="submit"]').click();
    await expect(page).toHaveURL(/\/admin\/dashboard/, { timeout: 15000 });
  });

  test('01: Claims tab displays Claims Registry with status filtering', async ({ page }) => {
    await page.locator('button:has-text("Claims")').first().click();
    await expect(page.locator('text=Claims Registry')).toBeVisible();

    // Verify status filter pills
    await expect(page.locator('button:has-text("All")')).toBeVisible();
    await expect(page.locator('button:has-text("Submitted")')).toBeVisible();
    await expect(page.locator('button:has-text("Approved")')).toBeVisible();
    await expect(page.locator('button:has-text("Rejected")')).toBeVisible();

    // Verify claim table headers
    await expect(page.locator('th:has-text("Claim #")')).toBeVisible();
    await expect(page.locator('th:has-text("Amount Claimed")')).toBeVisible();
    await expect(page.locator('th:has-text("Status")')).toBeVisible();
    await expect(page.locator('th:has-text("Actions")')).toBeVisible();
  });

  test('02: Billing tab displays monthly billing lifecycle and trigger control', async ({ page }) => {
    await page.locator('button:has-text("Billing")').first().click();
    await expect(page.locator('text=Billing Lifecycle & Payment Tracking')).toBeVisible();

    // Verify Run Billing Now button exists
    const runBillingBtn = page.locator('button:has-text("Run Billing Now")');
    await expect(runBillingBtn).toBeVisible();

    // Verify billing metric summary cards
    await expect(page.locator('text=Paid').first()).toBeVisible();
    await expect(page.locator('text=Failed').first()).toBeVisible();
    await expect(page.locator('text=Retry Scheduled').first()).toBeVisible();
    await expect(page.locator('text=Pending').first()).toBeVisible();
  });

  test('03: Triggering Run Billing Now processes without database truncation error', async ({ page }) => {
    await page.locator('button:has-text("Billing")').first().click();
    await expect(page.locator('text=Billing Lifecycle & Payment Tracking')).toBeVisible();

    const runBillingBtn = page.locator('button:has-text("Run Billing Now")');
    await runBillingBtn.click();

    // Expect either success notification banner or updated record count without 500 error
    await expect(page.locator('text=Billing run triggered successfully').or(page.locator('text=Running...')).or(page.locator('text=Generated:'))).toBeVisible({ timeout: 10000 });
  });
});
