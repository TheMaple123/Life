# 页面标题间距

- 以页面大标题的文字布局底边为起点，到首项内容或首个分组标题的文字布局顶边统一留 **18 dp**。
- 标准页面使用 `TodoTopAppBar`，首项为分组标题时传 `startsWithSectionTitle = true`，并使用默认间距的 Miuix `SmallTitle`。不要再叠加表单或列表的顶部留白。
- 自定义页面标题使用 `TodoPageSpacing.TitleToFirstItem`，并计入自适应尺寸计算。日历例外：月份标题栏和星期栏之间不加留白。弹窗和底部面板沿用各自的间距。
