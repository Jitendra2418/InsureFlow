import { test, expect } from '@playwright/test';

test.describe('E2E: Operations Command Center & Live Analytics', () => {

  test.beforeEach(async ({ page }) => {
    await page.goto('/admin/login');
    await page.getByRole('button', { name: 'Operator', exact: true }).click();
    await page.locator('input[type="email"]').fill('operator_e2e@insureflow.com');
    await page.locator('input[type="password"]').fill('Password123!');
    await page.locator('button[type="submit"]').click();
    await expect(page).toHaveURL(/\/operations\/dashboard/, { timeout: 15000 });
  });

  test('01: Operations portal displays 4 operational KPI summary cards', async ({ page }) => {
    await expect(page.locator('text=Real-Time Operational Analytics')).toBeVisible();
    await expect(page.locator('text=Total Enrollments').first()).toBeVisible();
    await expect(page.locator('text=Avg Response Rate').first()).toBeVisible();
    await expect(page.locator('text=Active Policies').first()).toBeVisible();
    await expect(page.locator('text=Open Claims').first()).toBeVisible();
  });

  test('02: Tab 1: Campaign Enrollments table renders correct columns and data', async ({ page }) => {
    await page.locator('button:has-text("Campaign Enrollments")').first().click();
    await expect(page.locator('h2:has-text("Enrollments per Campaign")')).toBeVisible();
    await expect(page.locator('th:has-text("Campaign ID")')).toBeVisible();
    await expect(page.locator('th:has-text("Campaign Name")')).toBeVisible();
    await expect(page.locator('th:has-text("Partner Bank")')).toBeVisible();
    await expect(page.locator('th:has-text("Product")')).toBeVisible();
    await expect(page.locator('th:has-text("Total Enrollments")')).toBeVisible();
  });

  test('03: Tab 2: Segment Response Rates renders conversion percentages', async ({ page }) => {
    await page.locator('button:has-text("Segment Response Rates")').first().click();
    await expect(page.locator('h2:has-text("Response Rate per Segment")')).toBeVisible();
    await expect(page.locator('th:has-text("Spoken Key")')).toBeVisible();
    await expect(page.locator('th:has-text("Insurance Status")')).toBeVisible();
    await expect(page.locator('th:has-text("Target Audience")')).toBeVisible();
    await expect(page.locator('th:has-text("Response Rate (%)")')).toBeVisible();
  });

  test('04: Tab 3: Active Policies Registry displays in-force policies', async ({ page }) => {
    await page.locator('button:has-text("Active Policies")').first().click();
    await expect(page.locator('h2:has-text("Active In-Force Policies Registry")')).toBeVisible();
    await expect(page.locator('th:has-text("Policy #")')).toBeVisible();
    await expect(page.locator('th:has-text("Customer Name")')).toBeVisible();
    await expect(page.locator('th:has-text("Cover Amount")')).toBeVisible();
    await expect(page.locator('th:has-text("Monthly Premium")')).toBeVisible();
  });

  test('05: Tab 4: Open Claims displays claims across all statuses without actions column', async ({ page }) => {
    await page.locator('button:has-text("Open Claims")').first().click();
    await expect(page.locator('h2:has-text("Open Claims Under Adjudication")')).toBeVisible();
    await expect(page.locator('th:has-text("Claim #")')).toBeVisible();
    await expect(page.locator('th:has-text("Insured Person")')).toBeVisible();
    await expect(page.locator('th:has-text("Product Claimed")')).toBeVisible();
    await expect(page.locator('th:has-text("Incident Details")')).toBeVisible();
    await expect(page.locator('th:has-text("Claimed Amount")')).toBeVisible();
    await expect(page.locator('th:has-text("Status")')).toBeVisible();
    // Verify Actions column is removed as requested
    await expect(page.locator('th:has-text("Actions")')).not.toBeVisible();
  });

  test('06: Search filter in Operations tables dynamically filters records', async ({ page }) => {
    await page.locator('button:has-text("Campaign Enrollments")').click();
    const searchInput = page.locator('input[placeholder="Search table records..."]');
    await expect(searchInput).toBeVisible();
    await searchInput.fill('Axis');
    // Table should filter to matching rows
    await expect(page.locator('td:has-text("Axis")').first()).toBeVisible();
  });
});
