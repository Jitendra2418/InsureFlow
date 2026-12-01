import { test, expect } from '@playwright/test';

test.describe('E2E: Authentication & Role-Based Navigation Flow', () => {

  test('01: Customer login page renders branding and elements correctly', async ({ page }) => {
    await page.goto('/login');
    await expect(page).toHaveTitle(/InsureFlow/i);
    await expect(page.locator('text=Customer Sign In')).toBeVisible();
    await expect(page.locator('text=Customer Portal Only')).toBeVisible();
    await expect(page.locator('input[placeholder*="customer@example.com"]')).toBeVisible();
    await expect(page.locator('input[type="password"]')).toBeVisible();
    await expect(page.locator('button[type="submit"]')).toBeVisible();
  });

  test('02: Customer registration page fields validation', async ({ page }) => {
    await page.goto('/signup');
    await expect(page.locator('h2:has-text("Create Your Account")')).toBeVisible();
    await expect(page.locator('input[placeholder*="first name" i]')).toBeVisible();
    await expect(page.locator('input[placeholder*="last name" i]')).toBeVisible();
    await expect(page.locator('input[type="email"]')).toBeVisible();
    await expect(page.locator('input[type="password"]').first()).toBeVisible();
  });

  test('03: Admin login with role toggle between Administrator and Operator', async ({ page }) => {
    await page.goto('/admin/login');
    const adminToggle = page.getByRole('button', { name: 'Administrator', exact: true });
    const operatorToggle = page.getByRole('button', { name: 'Operator', exact: true });
    await expect(adminToggle).toBeVisible();
    await expect(operatorToggle).toBeVisible();

    // Toggle to Operator
    await operatorToggle.click();
    await expect(page.locator('label:has-text("Operator Email Address")')).toBeVisible();

    // Toggle back to Administrator
    await adminToggle.click();
    await expect(page.locator('label:has-text("Administrator Email Address")')).toBeVisible();
  });

  test('04: Admin authentication and dashboard access', async ({ page }) => {
    await page.goto('/admin/login');
    await page.locator('input[type="email"]').fill('admin_e2e@insureflow.com');
    await page.locator('input[type="password"]').fill('Password123!');
    await page.locator('button[type="submit"]').click();

    // Redirection to admin dashboard
    await expect(page).toHaveURL(/\/admin\/dashboard/, { timeout: 15000 });
    await expect(page.locator('text=Administrative & Operations Command Center')).toBeVisible();
    await expect(page.locator('button:has-text("Clients")')).toBeVisible();
    await expect(page.locator('button:has-text("Campaign")')).toBeVisible();
    await expect(page.locator('button:has-text("Claims")')).toBeVisible();
    await expect(page.locator('button:has-text("Billing")')).toBeVisible();
  });

  test('05: Operator authentication and Operations Dashboard access', async ({ page }) => {
    await page.goto('/admin/login');
    await page.getByRole('button', { name: 'Operator', exact: true }).click();
    await page.locator('input[type="email"]').fill('operator_e2e@insureflow.com');
    await page.locator('input[type="password"]').fill('Password123!');
    await page.locator('button[type="submit"]').click();

    // Redirection to operations dashboard
    await expect(page).toHaveURL(/\/operations\/dashboard/, { timeout: 15000 });
    await expect(page.locator('text=Operations Portal').first()).toBeVisible();
    await expect(page.locator('text=Total Enrollments').first()).toBeVisible();
    await expect(page.locator('text=Avg Response Rate').first()).toBeVisible();
    await expect(page.locator('text=Active Policies').first()).toBeVisible();
    await expect(page.locator('text=Open Claims').first()).toBeVisible();
  });
});
