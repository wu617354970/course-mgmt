/**
 * @file system-architecture-mindmap.js
 * @version 1.0.0
 * @author wuwg <wuwg@thunisoft.com>
 * @createTime 2026-12-23
 * @copyright thunisoft fd
 * @see [jsDoc中文文档]{@link http://www.dba.cn/book/jsdoc/JSDOCKuaiBiaoQianBLOCKTAGS/CONSTRUCTS.html}
 * @description 课程管理系统架构思维导图交互与布局
 * @updateTime 2026-12-23
 */

(function () {
  /**
   * 节点尺寸与间距，保证全展开后仍能扫读
   */
  const SIZE = {
    root: { h: 78 },
    module: { h: 34 },
    page: { h: 28 },
    ability: { h: 24 },
    formula: { h: 28 },
  };

  const FONT_FAMILY = '"Source Han Sans SC", "Noto Sans SC", "Microsoft YaHei", sans-serif';
  const measureCanvas = document.createElement("canvas");
  const measureCtx = measureCanvas.getContext("2d");
  const sizeCache = {};

  const GAP_X = 52;
  const GAP_Y = 7;
  const MIN_SCALE = 0.12;
  const MAX_SCALE = 2.4;

  /**
   * 架构树来自独立数据文件，便于维护节点
   */
  const TREE = window.FD_MINDMAP_TREE;
  if (!TREE) {
    window.console.error("未加载架构图节点数据");
    return;
  }

  const stageEl = document.getElementById("fdStage");
  const worldEl = document.getElementById("fdWorld");
  const linksEl = document.getElementById("fdLinks");
  const zoomLabelEl = document.getElementById("fdZoomLabel");

  const collapsedMap = {};
  const layoutMap = {};

  let scale = 1;
  let offsetX = 0;
  let offsetY = 0;
  let dragging = false;
  let dragStartX = 0;
  let dragStartY = 0;
  let originX = 0;
  let originY = 0;
  let moved = false;

  /**
   * 按节点类型返回测量字体
   */
  function getMeasureFont(node) {
    if (node.type === "root") {
      return '700 16px "Source Han Serif SC", "Noto Serif SC", "SimSun", serif';
    }
    if (node.type === "module") {
      return "700 13px " + FONT_FAMILY;
    }
    if (node.type === "page") {
      return "600 12px " + FONT_FAMILY;
    }
    return "400 11px " + FONT_FAMILY;
  }

  /**
   * 按节点类型返回左右内边距与边框占位
   */
  function getHorizontalExtra(node) {
    if (node.type === "root") {
      return 34;
    }
    if (node.type === "formula") {
      return 18;
    }
    return 22;
  }

  /**
   * 测量文字宽度，让节点框体贴合文字
   */
  function measureTextWidth(text, font) {
    measureCtx.font = font;
    return measureCtx.measureText(text || "").width;
  }

  /**
   * 读取节点尺寸：宽度跟随文字，高度仍按层级固定
   */
  function getSize(node) {
    if (sizeCache[node.id]) {
      return sizeCache[node.id];
    }

    const base = SIZE[node.type] || SIZE.ability;
    let textWidth = measureTextWidth(node.label, getMeasureFont(node));

    if (node.type === "root") {
      const subWidth = measureTextWidth(node.sub, "400 11px " + FONT_FAMILY);
      textWidth = Math.max(textWidth, subWidth);
    }

    const size = {
      w: Math.ceil(textWidth + getHorizontalExtra(node)),
      h: base.h,
    };
    sizeCache[node.id] = size;
    return size;
  }

  /**
   * 判断节点当前是否收起
   */
  function isCollapsed(node) {
    return Boolean(collapsedMap[node.id]);
  }

  /**
   * 计算子树占用高度，用于纵向排布
   */
  function getSubtreeHeight(node) {
    const size = getSize(node);
    if (!node.children || !node.children.length || isCollapsed(node)) {
      return size.h;
    }
    const childrenHeight = node.children.reduce(function (sum, child, index) {
      const gap = index === 0 ? 0 : GAP_Y;
      return sum + getSubtreeHeight(child) + gap;
    }, 0);
    return Math.max(size.h, childrenHeight);
  }

  /**
   * 按左右方向递归放置节点
   */
  function layoutBranch(node, x, y, side, color) {
    const size = getSize(node);
    layoutMap[node.id] = {
      node: node,
      x: x,
      y: y,
      w: size.w,
      h: size.h,
      side: side,
      color: color,
    };

    if (!node.children || !node.children.length || isCollapsed(node)) {
      return;
    }

    const totalHeight = node.children.reduce(function (sum, child, index) {
      const gap = index === 0 ? 0 : GAP_Y;
      return sum + getSubtreeHeight(child) + gap;
    }, 0);

    let cursor = y - totalHeight / 2;
    node.children.forEach(function (child) {
      const childHeight = getSubtreeHeight(child);
      const childY = cursor + childHeight / 2;
      const childSize = getSize(child);
      const childX =
        side === "right"
          ? x + size.w / 2 + GAP_X + childSize.w / 2
          : x - size.w / 2 - GAP_X - childSize.w / 2;
      layoutBranch(child, childX, childY, side, color);
      cursor += childHeight + GAP_Y;
    });
  }

  /**
   * 从中心向左右两侧排布整棵树
   */
  function layoutTree() {
    Object.keys(layoutMap).forEach(function (key) {
      delete layoutMap[key];
    });

    const rootSize = getSize(TREE);
    layoutMap[TREE.id] = {
      node: TREE,
      x: 0,
      y: 0,
      w: rootSize.w,
      h: rootSize.h,
      side: "center",
      color: "#1e3a5f",
    };

    ["left", "right"].forEach(function (side) {
      const modules = TREE.children.filter(function (item) {
        return item.side === side;
      });
      const totalHeight = modules.reduce(function (sum, child, index) {
        const gap = index === 0 ? 0 : 18;
        return sum + getSubtreeHeight(child) + gap;
      }, 0);
      let cursor = -totalHeight / 2;
      modules.forEach(function (mod) {
        const height = getSubtreeHeight(mod);
        const y = cursor + height / 2;
        const size = getSize(mod);
        const x =
          side === "right"
            ? rootSize.w / 2 + GAP_X + size.w / 2
            : -(rootSize.w / 2 + GAP_X + size.w / 2);
        layoutBranch(mod, x, y, side, mod.color);
        cursor += height + 18;
      });
    });
  }

  /**
   * 生成平滑连线
   */
  function buildLinkPath(from, to) {
    const startX = from.side === "left" || to.side === "left" ? from.x - from.w / 2 : from.x + from.w / 2;
    const endX = to.side === "left" ? to.x + to.w / 2 : to.x - to.w / 2;
    const startY = from.y;
    const endY = to.y;
    const midX = (startX + endX) / 2;
    return "M " + startX + " " + startY + " C " + midX + " " + startY + ", " + midX + " " + endY + ", " + endX + " " + endY;
  }

  /**
   * 计算当前可见节点包围盒
   */
  function getBounds() {
    const items = Object.keys(layoutMap).map(function (key) {
      return layoutMap[key];
    });
    const minX = Math.min.apply(
      null,
      items.map(function (item) {
        return item.x - item.w / 2;
      })
    );
    const maxX = Math.max.apply(
      null,
      items.map(function (item) {
        return item.x + item.w / 2;
      })
    );
    const minY = Math.min.apply(
      null,
      items.map(function (item) {
        return item.y - item.h / 2;
      })
    );
    const maxY = Math.max.apply(
      null,
      items.map(function (item) {
        return item.y + item.h / 2;
      })
    );
    return {
      minX: minX,
      maxX: maxX,
      minY: minY,
      maxY: maxY,
      width: maxX - minX,
      height: maxY - minY,
    };
  }

  /**
   * 把世界坐标变换应用到画布
   */
  function applyTransform() {
    worldEl.style.transform = "translate(" + offsetX + "px, " + offsetY + "px) scale(" + scale + ")";
    zoomLabelEl.textContent = Math.round(scale * 100) + "%";
  }

  /**
   * 自动缩放并居中，保证打开时能看到全图
   */
  function fitView() {
    const bounds = getBounds();
    const stageRect = stageEl.getBoundingClientRect();
    const padding = 48;
    const scaleX = (stageRect.width - padding * 2) / Math.max(bounds.width, 1);
    const scaleY = (stageRect.height - padding * 2) / Math.max(bounds.height, 1);
    scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, Math.min(scaleX, scaleY)));
    const centerX = (bounds.minX + bounds.maxX) / 2;
    const centerY = (bounds.minY + bounds.maxY) / 2;
    offsetX = stageRect.width / 2 - centerX * scale;
    offsetY = stageRect.height / 2 - centerY * scale;
    applyTransform();
  }

  /**
   * 绘制节点与连线
   */
  function render() {
    layoutTree();
    const bounds = getBounds();
    const svgPad = 40;
    linksEl.setAttribute("width", String(bounds.width + svgPad * 2));
    linksEl.setAttribute("height", String(bounds.height + svgPad * 2));
    linksEl.style.left = bounds.minX - svgPad + "px";
    linksEl.style.top = bounds.minY - svgPad + "px";
    linksEl.setAttribute(
      "viewBox",
      bounds.minX - svgPad + " " + (bounds.minY - svgPad) + " " + (bounds.width + svgPad * 2) + " " + (bounds.height + svgPad * 2)
    );

    const paths = [];
    Object.keys(layoutMap).forEach(function (id) {
      const current = layoutMap[id];
      const node = current.node;
      if (!node.children || isCollapsed(node)) {
        return;
      }
      node.children.forEach(function (child) {
        const childLayout = layoutMap[child.id];
        if (!childLayout) {
          return;
        }
        paths.push(
          '<path class="fd-mindmap__link" d="' +
            buildLinkPath(current, childLayout) +
            '" stroke="' +
            current.color +
            '"></path>'
        );
      });
    });
    linksEl.innerHTML = paths.join("");

    Array.prototype.slice.call(worldEl.querySelectorAll(".fd-mindmap__node")).forEach(function (el) {
      worldEl.removeChild(el);
    });

    Object.keys(layoutMap).forEach(function (id) {
      const item = layoutMap[id];
      const node = item.node;
      const el = document.createElement("button");
      el.type = "button";
      el.className = "fd-mindmap__node fd-mindmap__node--" + node.type;
      el.style.left = item.x - item.w / 2 + "px";
      el.style.top = item.y - item.h / 2 + "px";
      el.style.width = item.w + "px";
      el.style.height = item.h + "px";
      el.setAttribute("data-id", node.id);

      if (node.type === "root") {
        el.innerHTML =
          '<span class="fd-mindmap__node-title">' +
          node.label +
          '</span><span class="fd-mindmap__node-sub">' +
          node.sub +
          "</span>";
      } else {
        el.textContent = node.label;
      }

      if (node.type === "module") {
        el.style.background = item.color;
        el.style.borderColor = item.color;
      }

      if (node.type === "page" || node.type === "formula") {
        el.style.color = item.color;
      }

      if (node.type !== "root" && node.children && node.children.length) {
        const toggle = document.createElement("span");
        toggle.className =
          "fd-mindmap__toggle " + (item.side === "left" ? "fd-mindmap__toggle--left" : "fd-mindmap__toggle--right");
        toggle.textContent = isCollapsed(node) ? "+" : "−";
        el.appendChild(toggle);
      }

      el.addEventListener("click", function (event) {
        event.stopPropagation();
        if (moved) {
          return;
        }
        if (node.type === "root" || !node.children || !node.children.length) {
          return;
        }
        collapsedMap[node.id] = !collapsedMap[node.id];
        render();
        fitView();
      });

      worldEl.appendChild(el);
    });
  }

  /**
   * 全部展开
   */
  function expandAll() {
    Object.keys(collapsedMap).forEach(function (key) {
      delete collapsedMap[key];
    });
    render();
    fitView();
  }

  /**
   * 全部收起，仅保留中心和一级模块
   */
  function collapseAll() {
    function walk(node, depth) {
      if (node.children && node.children.length && depth >= 1) {
        collapsedMap[node.id] = true;
      }
      (node.children || []).forEach(function (child) {
        walk(child, depth + 1);
      });
    }
    walk(TREE, 0);
    render();
    fitView();
  }

  /**
   * 绑定工具栏与画布交互
   */
  function bindEvents() {
    document.getElementById("fdExpandAll").addEventListener("click", expandAll);
    document.getElementById("fdCollapseAll").addEventListener("click", collapseAll);
    document.getElementById("fdResetView").addEventListener("click", fitView);

    stageEl.addEventListener("mousedown", function (event) {
      dragging = true;
      moved = false;
      dragStartX = event.clientX;
      dragStartY = event.clientY;
      originX = offsetX;
      originY = offsetY;
      stageEl.classList.add("fd-mindmap__stage--dragging");
    });

    window.addEventListener("mousemove", function (event) {
      if (!dragging) {
        return;
      }
      const dx = event.clientX - dragStartX;
      const dy = event.clientY - dragStartY;
      if (Math.abs(dx) > 3 || Math.abs(dy) > 3) {
        moved = true;
      }
      offsetX = originX + dx;
      offsetY = originY + dy;
      applyTransform();
    });

    window.addEventListener("mouseup", function () {
      dragging = false;
      stageEl.classList.remove("fd-mindmap__stage--dragging");
      window.setTimeout(function () {
        moved = false;
      }, 0);
    });

    stageEl.addEventListener(
      "wheel",
      function (event) {
        event.preventDefault();
        const rect = stageEl.getBoundingClientRect();
        const mouseX = event.clientX - rect.left;
        const mouseY = event.clientY - rect.top;
        const nextScale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale * (event.deltaY > 0 ? 0.92 : 1.08)));
        const worldX = (mouseX - offsetX) / scale;
        const worldY = (mouseY - offsetY) / scale;
        scale = nextScale;
        offsetX = mouseX - worldX * scale;
        offsetY = mouseY - worldY * scale;
        applyTransform();
      },
      { passive: false }
    );

    window.addEventListener("resize", fitView);
  }

  bindEvents();
  render();
  fitView();
})();
