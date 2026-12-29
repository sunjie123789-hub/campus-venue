import os
from playwright.sync_api import sync_playwright
with sync_playwright() as pw:
    browser=pw.chromium.launch(channel='chrome',headless=True)
    def login(name,width):
        page=browser.new_page(viewport={'width':width,'height':900})
        page.on('pageerror',lambda e:print('page error',e))
        page.on('dialog',lambda d:d.accept())
        page.set_default_timeout(6000)
        page.goto('http://127.0.0.1:18438/')
        page.get_by_placeholder('账号',exact=True).fill(name)
        page.get_by_placeholder('密码',exact=True).fill(os.environ['CAMPUS_DEMO_PASSWORD'])
        page.get_by_role('button',name='登录',exact=True).click()
        return page
    s=login('student03',375)
    s.locator('.seats button:enabled').first.click()
    s.locator('textarea').fill('浏览器联调')
    s.get_by_text('提交预约',exact=True).click()
    s.get_by_text('浏览器联调',exact=False).first.wait_for()
    print('student order OK')
    a=login('admin_all',1280)
    a.locator('section').filter(has_text='浏览器联调').first.get_by_text('核对用途并通过').click()
    a.locator('section').filter(has_text='浏览器联调').first.get_by_text('审核通过').wait_for()
    s.get_by_role('button',name='站内消息').click()
    s.get_by_text('审核通过',exact=True).first.wait_for()
    print('admin approval and notification OK')
    a.get_by_role('button',name='数据统计').click()
    a.locator('.bars i').first.wait_for()
    browser.close()

