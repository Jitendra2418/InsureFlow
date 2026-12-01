import { test, expect } from '@playwright/test';

test.describe('E2E: Admin Campaign & Event Segment Management', () => {

  test.beforeEach(async ({ page }) => {
    await page.goto('/admin/login');
    await page.locator('input[type="email"]').fill('admin_e2e@insureflow.com');
    await page.locator('input[type="password"]').fill('Password123!');
    await page.locator('button[type="submit"]').click();
    await expect(page).toHaveURL(/\/admin\/dashboard/, { timeout: 15000 });
  });

  test('01: Clients tab displays registered partner banks and metrics', async ({ page }) => {
    await page.locator('button:has-text("Clients")').first().click();
    await expect(page.locator('text=Partner Client Directory')).toBeVisible();
    // Verify client table headers
    await expect(page.locator('th:has-text("Client ID")')).toBeVisible();
    await expect(page.locator('th:has-text("Client Name")')).toBeVisible();
    await expect(page.locator('th:has-text("Status")')).toBeVisible();
  });

  test('02: Campaign tab displays campaign lifecycle and product mapping', async ({ page }) => {
    await page.locator('button:has-text("Campaign")').first().click();
    await expect(page.locator('text=Campaign Directory')).toBeVisible();
    await expect(page.locator('th:has-text("Campaign ID")')).toBeVisible();
    await expect(page.locator('th:has-text("Client")')).toBeVisible();
    await expect(page.locator('th:has-text("Product")')).toBeVisible();
  });

  test('03: Events tab displays communication channels and distribution target', async ({ page }) => {
    await page.locator('button:has-text("Events")').first().click();
    await expect(page.locator('text=Campaign Events Directory')).toBeVisible();
    await expect(page.locator('th:has-text("Event ID")')).toBeVisible();
    await expect(page.locator('th:has-text("Channel")')).toBeVisible();
  });

  test('04: Segment tab displays spoken keys and target audience statistics', async ({ page }) => {
    await page.locator('button:has-text("Segment")').first().click();
    await expect(page.locator('text=Segment Directory')).toBeVisible();
    await expect(page.locator('th:has-text("Spoken Key")')).toBeVisible();
    await expect(page.locator('th:has-text("Insurance Status")')).toBeVisible();
    await expect(page.locator('th:has-text("Target Audience")')).toBeVisible();
  });

  test('05: Seamless tab switching updates live data without requiring re-login', async ({ page }) => {
    // Switch rapidly through tabs
    await page.locator('button:has-text("Clients")').first().click();
    await expect(page.locator('text=Partner Client Directory')).toBeVisible();

    await page.locator('button:has-text("Campaign")').first().click();
    await expect(page.locator('text=Campaign Directory')).toBeVisible();

    await page.locator('button:has-text("Segment")').first().click();
    await expect(page.locator('text=Segment Directory')).toBeVisible();

    await page.locator('button:has-text("Clients")').first().click();
    await expect(page.locator('text=Partner Client Directory')).toBeVisible();
  });
});
